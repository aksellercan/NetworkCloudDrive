package com.cloud.NetworkCloudDrive.Models.Domain;

public class DeletionResults extends Benchmark {
    private int successful_removals = 0;
    private int removal_failures = 0;

    public DeletionResults() {
    }

    public void incrementSuccessfulRemovals() {
        this.successful_removals++;
    }

    public void incrementRemovalFailures() {
        this.removal_failures++;
    }

    public int getSuccessful_removals() {
        return successful_removals;
    }

    public int getRemoval_failures() {
        return removal_failures;
    }

    @Override
    public String toString() {
        return String.format(
                "Results\nSuccessfully Removed Files: %d\nFiles Failed to Remove: %d\nTime Taken: %d ms\n",
                this.successful_removals, this.removal_failures, getTimeTaken());
    }
}
