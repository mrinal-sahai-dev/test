package com.applicate.unnati.validation;

import com.applicate.services.channelkart.models.CommonDataModel;
import com.salescode.dim.etl.OperationResult;
import com.salescode.dim.etl.validation.AbstractValidationRule;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

public class UserValidation extends AbstractValidationRule<CommonDataModel> {

    // Validation patterns
    private static final Pattern UUID_PATTERN = Pattern.compile(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    );
    
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"
    );
    
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^(\\+\\d{1,3}[- ]?)?\\(?\\d{3}\\)?[- ]?\\d{3}[- ]?\\d{4}$"
    );
    
    // Valid status values
    private static final Set<String> VALID_STATUSES = new HashSet<>(
        Arrays.asList("active", "inactive", "suspended", "pending")
    );

    @Override
    public OperationResult.StepResult apply(CommonDataModel cdm) {
        try {
            StringBuilder errors = new StringBuilder();
            boolean isValid = true;

            // Validate user_id - must be valid UUID format
            String userId = getFieldValue(cdm, "user_id");
            if (!validateUserId(userId)) {
                errors.append("Invalid user ID format - must be a valid UUID; ");
                isValid = false;
            }

            // Validate user_name - must not be empty and properly formatted
            String userName = getFieldValue(cdm, "user_name");
            if (!validateUserName(userName)) {
                errors.append("Invalid user name - must not be empty and properly formatted; ");
                isValid = false;
            }

            // Validate user_email - must be valid email format and check for duplicates
            String userEmail = getFieldValue(cdm, "user_email");
            if (!validateUserEmail(userEmail)) {
                errors.append("Invalid email format; ");
                isValid = false;
            }

            // Validate user_phone - validate phone number format and country codes
            String userPhone = getFieldValue(cdm, "user_phone");
            if (userPhone != null && !validateUserPhone(userPhone)) {
                errors.append("Invalid phone number format; ");
                isValid = false;
            }

            // Validate user_status - must be one of: active, inactive, suspended, pending
            String userStatus = getFieldValue(cdm, "user_status");
            if (!validateUserStatus(userStatus)) {
                errors.append("Invalid status - must be one of: active, inactive, suspended, pending; ");
                isValid = false;
            }

            if (isValid) {
                return new OperationResult.StepResult(OperationResult.Status.OK, "User validation passed");
            } else {
                return new OperationResult.StepResult(OperationResult.Status.ERROR, 
                    "User validation failed: " + errors.toString().trim());
            }

        } catch (Exception e) {
            return new OperationResult.StepResult(OperationResult.Status.ERROR, 
                "Error during user validation: " + e.getMessage());
        }
    }

    /**
     * Validate that user ID is a valid UUID format
     */
    private boolean validateUserId(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return false; // Required field
        }
        
        String trimmedId = userId.trim();
        
        // Check UUID format
        if (!UUID_PATTERN.matcher(trimmedId).matches()) {
            return false;
        }
        
        // Additional length validation as suggested in comments
        if (trimmedId.length() != 36) {
            return false;
        }
        
        return true;
    }

    /**
     * Validate user name is not empty and properly formatted
     */
    private boolean validateUserName(String userName) {
        if (userName == null || userName.trim().isEmpty()) {
            return false; // Required field
        }
        
        String trimmedName = userName.trim();
        
        // Check minimum length
        if (trimmedName.length() < 2) {
            return false;
        }
        
        // Check maximum length (reasonable limit)
        if (trimmedName.length() > 100) {
            return false;
        }
        
        // Check for valid characters (letters, spaces, hyphens, apostrophes)
        if (!trimmedName.matches("^[a-zA-Z\\s\\-']+$")) {
            return false;
        }
        
        // Check that it's not just spaces or special characters
        if (!trimmedName.matches(".*[a-zA-Z].*")) {
            return false;
        }
        
        return true;
    }

    /**
     * Validate email format and check for duplicates
     */
    private boolean validateUserEmail(String userEmail) {
        if (userEmail == null || userEmail.trim().isEmpty()) {
            return false; // Required field
        }
        
        String trimmedEmail = userEmail.trim();
        
        // Check email format
        if (!EMAIL_PATTERN.matcher(trimmedEmail).matches()) {
            return false;
        }
        
        // Check length constraints
        if (trimmedEmail.length() > 254) { // RFC 5321 limit
            return false;
        }
        
        // Check local part length (before @)
        String[] parts = trimmedEmail.split("@");
        if (parts[0].length() > 64) { // RFC 5321 limit
            return false;
        }
        
        // Domain validation as suggested in comments
        String domain = parts[1].toLowerCase();
        if (!isValidDomain(domain)) {
            return false;
        }
        
        // TODO: Implement duplicate check against database
        // This would require database access to check for existing emails
        
        return true;
    }

    /**
     * Validate phone number format and country codes
     */
    private boolean validateUserPhone(String userPhone) {
        if (userPhone == null || userPhone.trim().isEmpty()) {
            return true; // Optional field
        }
        
        String trimmedPhone = userPhone.trim();
        
        // Check basic phone format
        if (!PHONE_PATTERN.matcher(trimmedPhone).matches()) {
            return false;
        }
        
        // Check length constraints
        if (trimmedPhone.length() < 10 || trimmedPhone.length() > 20) {
            return false;
        }
        
        // Additional country code validation
        if (trimmedPhone.startsWith("+")) {
            String countryCode = extractCountryCode(trimmedPhone);
            if (!isValidCountryCode(countryCode)) {
                return false;
            }
        }
        
        return true;
    }

    /**
     * Validate status is one of: active, inactive, suspended, pending
     */
    private boolean validateUserStatus(String userStatus) {
        if (userStatus == null || userStatus.trim().isEmpty()) {
            return false; // Required field
        }
        
        String trimmedStatus = userStatus.trim().toLowerCase();
        return VALID_STATUSES.contains(trimmedStatus);
    }

    /**
     * Validate domain name format
     */
    private boolean isValidDomain(String domain) {
        if (domain == null || domain.isEmpty()) {
            return false;
        }
        
        // Basic domain validation
        if (domain.length() > 253) {
            return false;
        }
        
        // Check domain format
        if (!domain.matches("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
            return false;
        }
        
        // Check for consecutive dots
        if (domain.contains("..")) {
            return false;
        }
        
        return true;
    }

    /**
     * Extract country code from phone number
     */
    private String extractCountryCode(String phone) {
        if (phone.startsWith("+")) {
            // Extract digits after + until we hit a non-digit or space/dash
            StringBuilder countryCode = new StringBuilder();
            for (int i = 1; i < phone.length() && i < 5; i++) {
                char c = phone.charAt(i);
                if (Character.isDigit(c)) {
                    countryCode.append(c);
                } else {
                    break;
                }
            }
            return countryCode.toString();
        }
        return "";
    }

    /**
     * Validate country code (basic validation for common codes)
     */
    private boolean isValidCountryCode(String countryCode) {
        if (countryCode == null || countryCode.isEmpty()) {
            return false;
        }
        
        // Basic validation - country codes are 1-3 digits
        if (countryCode.length() < 1 || countryCode.length() > 3) {
            return false;
        }
        
        // Check if it's all digits
        if (!countryCode.matches("\\d+")) {
            return false;
        }
        
        // Basic range check (1-999)
        int code = Integer.parseInt(countryCode);
        return code >= 1 && code <= 999;
    }

    /**
     * Helper method to get field value from CommonDataModel
     */
    private String getFieldValue(CommonDataModel model, String fieldName) {
        // This would need to be implemented based on the actual CommonDataModel structure
        // For now, returning null as placeholder
        try {
            // Use reflection or direct field access based on CommonDataModel implementation
            return null; // Placeholder - implement based on actual model structure
        } catch (Exception e) {
            return null;
        }
    }
}