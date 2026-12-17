package com.cloud.NetworkCloudDrive.Models.Domain;

public class DeletionResults extends Benchmark {
    private int successful_io_removals = 0;
    private int successful_db_removals = 0;
    private int successful_removals = 0;
    private int removal_failures = 0;
    private int removal_io_failures = 0;
    private int removal_db_failures = 0;

    public DeletionResults() {
    }

    public void incrementSuccessfulRemovals() {
        this.successful_removals++;
    }

    public void incrementRemovalFailures() {
        this.removal_failures++;
    }

    public void incrementBothIOAndDBSuccessfulRemovals() {
        this.successful_db_removals++;
        this.successful_io_removals++;
    }

    public void incrementIOSuccessfulRemovals() {
        this.successful_io_removals++;
    }

    public void incrementDBSuccessfulRemovals() {
        this.successful_db_removals++;
    }

    public void incrementBothIOAndDBRemovalFailures() {
        this.removal_io_failures++;
        this.removal_db_failures++;
    }

    public void incrementIORemovalFailures() {
        this.removal_io_failures++;
    }

    public void incrementDBRemovalFailures() {
        this.removal_db_failures++;
    }

    public void ioOneUpOneDown() {
        this.successful_io_removals++;
        this.removal_db_failures++;
    }

    public void dbOneUpOneDown() {
        this.removal_io_failures++;
        this.successful_db_removals++;
    }

    public void incrementSuccessfulRemovals(boolean ioStatus, boolean dbStatus) {
        if (ioStatus) {
            this.successful_io_removals++;
        } else {
            this.removal_io_failures++;
        }
        if (dbStatus) {
            this.successful_db_removals++;
        } else {
            this.removal_db_failures++;
        }
    }

    public int getSuccessful_removals() {
        return this.successful_db_removals + this.successful_io_removals;
    }


    public int getRemoval_failures() {
        return this.removal_db_failures + this.removal_io_failures;
    }

    public int getSuccessful_io_removals() {
        return successful_io_removals;
    }

    public int getSuccessful_db_removals() {
        return successful_db_removals;
    }

    public int getRemoval_io_failures() {
        return removal_io_failures;
    }

    public int getRemoval_db_failures() {
        return removal_db_failures;
    }

    @Override
    public String toString() {
        return String.format(
                "Results\nSuccessfully Removed Files: %d\nFiles Failed to Remove: %d\nTime Taken: %d ms\n",
                this.successful_removals, this.removal_failures, getTimeTaken());
    }
}
