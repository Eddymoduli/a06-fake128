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

        // La/a;.X() -> totale arrotondato a potenza di 2 (64 GiB). Forziamo 128 GiB.
        try {
            XposedHelpers.findAndHookMethod("a.a", lpparam.classLoader, "X", new XC_MethodReplacement() {
                @Override
                protected Object replaceHookedMethod(MethodHookParam param) throws Throwable {
                    return FAKE_TOTAL;
                }
            });
            XposedBridge.log(TAG + "hook a.a.X() OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook a.a.X() FAILED: " + t);
        }

        // StatFs.getAvailableBytes() -> aggiungiamo 64 GiB cosi usato/percentuale restano coerenti.
        try {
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
            XposedBridge.log(TAG + "hook StatFs.getAvailableBytes() OK");
        } catch (Throwable t) {
            XposedBridge.log(TAG + "hook StatFs FAILED: " + t);
        }
    }
}
