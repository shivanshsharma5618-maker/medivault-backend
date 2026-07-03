package com.medivault.medivault_backend.dto.response;

public class DashboardResponse {

    private long totalMedicines;
    private long activeMedicines;
    private long expiredMedicines;
    private long expiringWithin30Days;
    private long totalReminders;
    private long activeReminders;

    public DashboardResponse(long totalMedicines, long activeMedicines,
                             long expiredMedicines, long expiringWithin30Days,
                             long totalReminders, long activeReminders) {
        this.totalMedicines = totalMedicines;
        this.activeMedicines = activeMedicines;
        this.expiredMedicines = expiredMedicines;
        this.expiringWithin30Days = expiringWithin30Days;
        this.totalReminders = totalReminders;
        this.activeReminders = activeReminders;
    }

    public long getTotalMedicines() { return totalMedicines; }
    public long getActiveMedicines() { return activeMedicines; }
    public long getExpiredMedicines() { return expiredMedicines; }
    public long getExpiringWithin30Days() { return expiringWithin30Days; }
    public long getTotalReminders() { return totalReminders; }
    public long getActiveReminders() { return activeReminders; }
}
