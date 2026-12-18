package com.cloud.NetworkCloudDrive.Models.Domain;

public class IODeletionResults extends DeletionResults {
    private int successful_io_removals = 0;
    private int removal_io_failures = 0;

    public IODeletionResults(int successful_io_removals, int removal_io_failures) {
        this.removal_io_failures = removal_io_failures;
        this.successful_io_removals = successful_io_removals;
    }

    public int incrementSuccessfulIODeletions() {
        this.successful_io_removals++;
        return this.successful_io_removals;
    }

    public int incrementIODeletionFailures() {
        this.removal_io_failures++;
        return this.removal_io_failures;
    }

    public int getRemoval_io_failures() {
        return removal_io_failures;
    }

    public int getSuccessful_io_removals() {
        return successful_io_removals;
    }
}