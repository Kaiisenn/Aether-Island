package com.akira.island.shizuku;
interface IShizukuSystemBridge {
    boolean applyTecnoHiOsOptimizations(String packageName, String a11yComponent, String notifComponent);
    boolean setSystemAnimationScale(float scale);
    boolean setStatusBarIconHide(boolean hideClockAndBattery);
    String runDiagnosticCheck(String packageName);
    void destroy();
}
