package it.fake128.a06;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {
    private static final String TAG = "[A06-128GB] ";
    private static final String PKG_LOOL = "com.samsung.android.lool";
    private static final String PKG_MYFILES = "com.sec.android.app.myfiles";

    private static final long GIB = 1024L * 1024L * 1024L;
    private static final long FAKE_TOTAL_128 = 128_000_000_000L; // come mostra Samsung: 128 GB (base 10)
    private static final long DELTA_64 = 64_000_000_000L;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (PKG_MYFILES.equals(lpparam.packageName)) {
            hookMyFiles(lpparam);
        } else if (PKG_LOOL.equals(lpparam.packageName)) {
            hookLool(lpparam);
        }
    }

    // Samsung My Files (Gestisci archiviazione): w8.g e' la classe utility storage.
    // U(int) e g(long) = totale mostrato (64.000.000.000); T/S = spazio disponibile.
    private void hookMyFiles(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedBridge.log(TAG + "myfiles hooks process=" + lpparam.processName);
        hookAfter(lpparam, "w8.g", "U", new Class<?>[]{int.class}, new ResultFixer() {
            @Override public Object fix(Object[] args, Object result) { return FAKE_TOTAL_128; }
        });
        hookAfter(lpparam, "w8.g", "g", new Class<?>[]{long.class}, new ResultFixer() {
            @Override public Object fix(Object[] args, Object result) {
                long sum = (Long) args[0];
                if (sum > 40_000_000_000L) return FAKE_TOTAL_128;
                return result;
            }
        });
        hookAfter(lpparam, "w8.g", "T", new Class<?>[]{int.class, boolean.class}, new ResultFixer() {
            @Override public Object fix(Object[] args, Object result) {
                long v = (Long) result;
                return v > 0 ? (Object) (v + DELTA_64) : result;
            }
        });
        hookAfter(lpparam, "w8.g", "S", new Class<?>[]{int.class}, new ResultFixer() {
            @Override public Object fix(Object[] args, Object result) {
                long v = (Long) result;
                return v > 0 ? (Object) (v + DELTA_64) : result;
            }
        });
    }

    private void hookLool(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedBridge.log(TAG + "lool hooks process=" + lpparam.processName);
        try {
            XposedHelpers.findAndHookMethod("a.a", lpparam.classLoader, "X", new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) {
                    return 128L * GIB;
                }
            });
            XposedHelpers.findAndHookMethod("android.os.StatFs", lpparam.classLoader, "getAvailableBytes", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object res = param.getResult();
                    if (res instanceof Long) {
                        long v = (Long) res;
                        if (v > 0) param.setResult(v + 64L * GIB);
                    }
                }
            });
        } catch (Throwable t) {
            XposedBridge.log(TAG + "lool hooks FAILED: " + t);
        }
    }

    private interface ResultFixer {
        Object fix(Object[] args, Object result);
    }

    private void hookAfter(XC_LoadPackage.LoadPackageParam lp, String cls, String method, Class<?>[] types, final ResultFixer fixer) {
        try {
            final String label = cls + "." + method;
            Object[] call = new Object[types.length + 1];
            System.arraycopy(types, 0, call, 0, types.length);
            call[types.length] = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object orig = param.getResult();
                    Object fixed = fixer.fix(param.args, orig);
                    if (fixed != null && !fixed.equals(orig)) param.setResult(fixed);
                }
            };
            XposedHelpers.findAndHookMethod(cls, lp.classLoader, method, call);
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook " + cls + "." + method + " FAILED: " + t);
        }
    }
}
