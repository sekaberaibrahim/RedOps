package com.redops.modules.password;

import java.util.ArrayList;
import java.util.List;

public class PasswordPolicyAuditor {
    public record PolicyFinding(boolean passed, String rule, String message) {}

    public List<PolicyFinding> audit(String password) {
        if (password == null) password = "";
        List<PolicyFinding> findings = new ArrayList<>();

        findings.add(new PolicyFinding(password.length() >= 12, "Minimum length",
                password.length() >= 12 ? "Password length is 12 characters or more." : "Password is shorter than 12 characters."));
        findings.add(new PolicyFinding(password.matches(".*[A-Z].*"), "Uppercase", hasRule(password, "[A-Z]", "uppercase letter")));
        findings.add(new PolicyFinding(password.matches(".*[a-z].*"), "Lowercase", hasRule(password, "[a-z]", "lowercase letter")));
        findings.add(new PolicyFinding(password.matches(".*\\d.*"), "Digit", hasRule(password, "\\d", "digit")));
        findings.add(new PolicyFinding(password.matches(".*[^A-Za-z0-9 ].*"), "Symbol", hasRule(password, "[^A-Za-z0-9 ]", "symbol")));

        boolean containsRepeatedRun = password.matches(".*(.)\\1{2,}.*");
        findings.add(new PolicyFinding(!containsRepeatedRun, "Repeated characters",
                containsRepeatedRun ? "Password contains a run of repeated characters." : "No repeated-character run detected."));

        return List.copyOf(findings);
    }

    private String hasRule(String password, String regex, String label) {
        return password.matches(".*" + regex + ".*")
                ? "Password contains an " + label + "."
                : "Password does not contain an " + label + ".";
    }

    public double estimatedEntropy(String password) {
        if (password == null || password.isEmpty()) return 0;
        int poolSize = 0;
        if (password.matches(".*[a-z].*")) poolSize += 26;
        if (password.matches(".*[A-Z].*")) poolSize += 26;
        if (password.matches(".*\\d.*")) poolSize += 10;
        if (password.matches(".*[^A-Za-z0-9 ].*")) poolSize += 32;
        if (password.contains(" ")) poolSize += 1;
        if (poolSize == 0) return 0;
        return password.length() * (Math.log(poolSize) / Math.log(2));
    }
}
