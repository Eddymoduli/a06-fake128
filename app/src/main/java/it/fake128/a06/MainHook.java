package it.fake128.a06;

import android.content.Context;
import java.io.File;
import java.util.concurrent.atomic.AtomicInteger;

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
    private static final long FAKE_TOTAL = 128L * GIB;
    private static final long EXTRA_FREE = 64L * GIB;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) throws Throwable {
        if (PKG_LOOL.equals(lpparam.packageName)) {
            hookLool(lpparam);
        } else if (PKG_MYFILES.equals(lpparam.packageName)) {
            hookMyFiles(lpparam);
        }
    }

    private void hookLool(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedBridge.log(TAG + "loading lool hooks process=" + lpparam.processName);
        try {
            XposedHelpers.findAndHookMethod("a.a", lpparam.classLoader, "X", new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) throws Throwable {
                    return FAKE_TOTAL;
                }
            });
            XposedHelpers.findAndHookMethod("android.os.StatFs", lpparam.classLoader, "getAvailableBytes", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    Object res = param.getResult();
                    if (res instanceof Long) {
                        long v = (Long) res;
                        if (v > 0) param.setResult(v + EXTRA_FREE);
                    }
                }
            });
            XposedBridge.log(TAG + "lool hooks OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "lool hooks FAILED: " + t);
        }
    }

    private void hookMyFiles(XC_LoadPackage.LoadPackageParam lpparam) {
        XposedBridge.log(TAG + "loading myfiles hooks process=" + lpparam.processName);
        hookLogged(lpparam, "w8.g", "S", "myS", new Class<?>[]{int.class});
        hookLogged(lpparam, "w8.g", "T", "myT", new Class<?>[]{int.class, boolean.class});
        hookLogged(lpparam, "w8.g", "U", "myU", new Class<?>[]{int.class});
        hookLogged(lpparam, "w8.g", "g", "myg", new Class<?>[]{long.class});

        try {
            XposedHelpers.findAndHookMethod("android.os.StatFs", lpparam.classLoader, "getTotalBytes", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    XposedBridge.log(TAG + "StatFs.getTotalBytes -> " + param.getResult());
                }
            });
            XposedHelpers.findAndHookMethod("android.os.StatFs", lpparam.classLoader, "getAvailableBytes", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    XposedBridge.log(TAG + "StatFs.getAvailableBytes -> " + param.getResult());
                }
            });
            XposedHelpers.findAndHookMethod(File.class, "getTotalSpace", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    XposedBridge.log(TAG + "File.getTotalSpace " + ((File) param.thisObject).getPath() + " -> " + param.getResult());
                }
            });
            XposedHelpers.findAndHookMethod(File.class, "getUsableSpace", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    XposedBridge.log(TAG + "File.getUsableSpace " + ((File) param.thisObject).getPath() + " -> " + param.getResult());
                }
            });
            XposedBridge.log(TAG + "myfiles framework hooks OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "myfiles framework hooks FAILED: " + t);
        }
    }

    private void hookLogged(XC_LoadPackage.LoadPackageParam lp, String cls, final String method, final String label, Class<?>[] params) {
        try {
            Object[] call = new Object[params.length + 1];
            System.arraycopy(params, 0, call, 0, params.length);
            call[params.length] = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object a0 = param.args.length > 0 ? param.args[0] : null;
                    XposedBridge.log(TAG + label + "(" + a0 + ") -> " + param.getResult());
                }
            };
            XposedHelpers.findAndHookMethod(cls, lp.classLoader, method, call);
            XposedBridge.log(TAG + "hook " + cls + "." + method + " OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook " + cls + "." + method + " FAILED: " + t);
        }
    }
}
