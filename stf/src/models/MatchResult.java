package models;

import java.util.List;

public class MatchResult {
    private double percentage;
    private List<String> matchingSkills;
    private List<String> missingSkills;
    private int totalRequiredSkills;
    private boolean eligible;

    public MatchResult(double percentage, List<String> matchingSkills, List<String> missingSkills, int totalRequiredSkills, boolean eligible) {
        this.percentage = percentage;
        this.matchingSkills = matchingSkills;
        this.missingSkills = missingSkills;
        this.totalRequiredSkills = totalRequiredSkills;
        this.eligible = eligible;
    }

    public double getPercentage() {
        return percentage;
    }

    public int getPercentageRounded() {
        return (int) Math.round(percentage);
    }

    public List<String> getMatchingSkills() {
        return matchingSkills;
    }

    public List<String> getMissingSkills() {
        return missingSkills;
    }

    public int getTotalRequiredSkills() {
        return totalRequiredSkills;
    }

    public boolean isEligible() {
        return eligible;
    }
}
