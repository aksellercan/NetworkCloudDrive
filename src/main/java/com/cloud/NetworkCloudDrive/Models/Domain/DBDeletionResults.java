package com.cloud.NetworkCloudDrive.Models.Domain;

public class DBDeletionResults extends DeletionResults {
    private int successful_db_removals = 0;
    private int removal_db_failures = 0;

    public DBDeletionResults(int successful_db_removals, int removal_db_failures) {
        this.successful_db_removals = successful_db_removals;
        this.removal_db_failures = removal_db_failures;
    }

    public int incrementSuccessfulDBDeletions() {
        this.successful_db_removals++;
        return this.successful_db_removals;
    }

    public int incrementDBDeletionFailures() {
        this.removal_db_failures++;
        return this.removal_db_failures;
    }

    public int getSuccessful_db_removals() {
        return successful_db_removals;
    }

    public int getRemoval_db_failures() {
        return removal_db_failures;
    }
}