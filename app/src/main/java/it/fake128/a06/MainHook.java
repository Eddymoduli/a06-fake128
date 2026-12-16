package it.fake128.a06;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {
    private static final String TAG = "[A06-128GB] ";
    private static final String TARGET_PKG = "com.samsung.android.lool";
    private static final long GIB = 1024L * 1024L * 1024L;
    private static final long FAKE_TOTAL = 128L * GIB;
    private static final long EXTRA_FREE = 64L * GIB;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (!TARGET_PKG.equals(lpparam.packageName)) return;
        XposedBridge.log(TAG + "loading hooks in " + lpparam.packageName + " process=" + lpparam.processName);

        try {
            XposedHelpers.findAndHookMethod("a.a", lpparam.classLoader, "X", new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) throws Throwable {
                    XposedBridge.log(TAG + "X() called -> " + FAKE_TOTAL);
                    return FAKE_TOTAL;
                }
            });
            XposedBridge.log(TAG + "hook a.a.X() OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook a.a.X() FAILED: " + t);
        }

        try {
            XposedHelpers.findAndHookMethod("android.os.StatFs", lpparam.classLoader, "getAvailableBytes", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    Object res = param.getResult();
                    if (res instanceof Long) {
                        long v = (Long) res;
                        if (v > 0) {
                            param.setResult(v + EXTRA_FREE);
                            XposedBridge.log(TAG + "StatFs.getAvailableBytes " + v + " -> " + (v + EXTRA_FREE));
                        }
                    }
                }
            });
            XposedBridge.log(TAG + "hook StatFs.getAvailableBytes() OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook StatFs FAILED: " + t);
        }

        hookLogger(lpparam, "J", long.class);
        hookLogger(lpparam, "K", android.content.Context.class, long.class);
    }

    private void hookLogger(XC_LoadPackage.LoadPackageParam lp, final String name, final Class<?>... args) {
        try {
            Class<?>[] params = new Class<?>[args.length + 1];
            System.arraycopy(args, 0, params, 0, args.length);
            params[args.length] = XC_MethodHook.class;
            Object[] call = new Object[args.length + 1];
            System.arraycopy(args, 0, call, 0, args.length);
            call[args.length] = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    Object a0 = args.length > 0 ? param.args[0] : null;
                    XposedBridge.log(TAG + name + " args=" + a0 + " -> " + param.getResult());
                }
            };
            XposedHelpers.findAndHookMethod("a.a", lp.classLoader, name, call);
            XposedBridge.log(TAG + "hook a.a." + name + " OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook a.a." + name + " FAILED: " + t);
        }
    }
}
