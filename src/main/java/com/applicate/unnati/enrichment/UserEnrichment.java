package com.applicate.unnati.enrichment;

import com.applicate.services.channelkart.models.CommonDataModel;
import com.salescode.dim.etl.EnrichmentResult;
import com.salescode.dim.etl.OperationResult;
import com.salescode.dim.etl.enrichment.AbstractEnrichment;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UserEnrichment extends AbstractEnrichment<CommonDataModel> {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^(.+)@(.+)$");
    private static final Pattern ADDRESS_COMPONENTS_PATTERN = Pattern.compile(
        "^(.+?)(?:,\\s*(.+?))?(?:,\\s*([A-Z]{2}))?(?:,?\\s*(\\d{5}(?:-\\d{4})?))?"
    );

    @Override
    public EnrichmentResult apply(CommonDataModel commonDataModel) {
        try {
            Map<String, Object> enrichedData = new HashMap<>();
            boolean hasEnrichments = false;

            // Enrich user_id with hash value for security
            String userId = getFieldValue(commonDataModel, "user_id");
            if (userId != null) {
                String idHash = generateHash(userId);
                enrichedData.put("id_hash", idHash);
                hasEnrichments = true;
            }

            // Extract name length and format information
            String userName = getFieldValue(commonDataModel, "user_name");
            if (userName != null) {
                enrichedData.put("name_length", userName.length());
                enrichedData.put("name_word_count", userName.trim().split("\\s+").length);
                enrichedData.put("name_format", determineNameFormat(userName));
                hasEnrichments = true;
            }

            // Extract domain from email address
            String userEmail = getFieldValue(commonDataModel, "user_email");
            if (userEmail != null) {
                String emailDomain = extractEmailDomain(userEmail);
                if (emailDomain != null) {
                    enrichedData.put("email_domain", emailDomain);
                    enrichedData.put("email_provider_type", categorizeEmailProvider(emailDomain));
                    hasEnrichments = true;
                }
            }

            // Extract address components (street, city, state, zip)
            String userAddress = getFieldValue(commonDataModel, "user_address");
            if (userAddress != null) {
                Map<String, String> addressComponents = extractAddressComponents(userAddress);
                if (!addressComponents.isEmpty()) {
                    enrichedData.put("address_components", addressComponents);
                    enrichedData.put("address_component_count", addressComponents.size());
                    hasEnrichments = true;
                }
            }

            // Add enriched data to the common data model
            if (hasEnrichments) {
                addEnrichedDataToModel(commonDataModel, enrichedData);
                return new EnrichmentResult(OperationResult.Status.OK, 
                    "User data enriched successfully with " + enrichedData.size() + " additional fields");
            } else {
                return new EnrichmentResult(OperationResult.Status.OK, 
                    "No enrichment data available for user");
            }

        } catch (Exception e) {
            return new EnrichmentResult(OperationResult.Status.ERROR, 
                "Error during user data enrichment: " + e.getMessage());
        }
    }

    /**
     * Generate SHA-256 hash for user ID security enrichment
     */
    private String generateHash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            // Fallback to simple hash if SHA-256 is not available
            return String.valueOf(input.hashCode());
        }
    }

    /**
     * Determine the format of the user name (e.g., "First Last", "Last, First", etc.)
     */
    private String determineNameFormat(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "EMPTY";
        }
        
        name = name.trim();
        if (name.contains(",")) {
            return "LAST_FIRST";
        } else if (name.split("\\s+").length == 1) {
            return "SINGLE_NAME";
        } else if (name.split("\\s+").length == 2) {
            return "FIRST_LAST";
        } else {
            return "MULTIPLE_NAMES";
        }
    }

    /**
     * Extract domain from email address
     */
    private String extractEmailDomain(String email) {
        if (email == null || email.trim().isEmpty()) {
            return null;
        }
        
        Matcher matcher = EMAIL_PATTERN.matcher(email.trim());
        if (matcher.matches()) {
            return matcher.group(2).toLowerCase();
        }
        return null;
    }

    /**
     * Categorize email provider type (business, personal, etc.)
     */
    private String categorizeEmailProvider(String domain) {
        if (domain == null) {
            return "UNKNOWN";
        }
        
        domain = domain.toLowerCase();
        if (domain.equals("gmail.com") || domain.equals("yahoo.com") || 
            domain.equals("hotmail.com") || domain.equals("outlook.com") ||
            domain.equals("aol.com") || domain.equals("icloud.com")) {
            return "PERSONAL";
        } else if (domain.contains("edu")) {
            return "EDUCATIONAL";
        } else if (domain.contains("gov")) {
            return "GOVERNMENT";
        } else {
            return "BUSINESS";
        }
    }

    /**
     * Extract address components from address string
     */
    private Map<String, String> extractAddressComponents(String address) {
        Map<String, String> components = new HashMap<>();
        
        if (address == null || address.trim().isEmpty()) {
            return components;
        }
        
        // Simple address parsing - can be enhanced based on specific requirements
        String[] parts = address.split(",");
        
        if (parts.length >= 1) {
            components.put("street", parts[0].trim());
        }
        if (parts.length >= 2) {
            components.put("city", parts[1].trim());
        }
        if (parts.length >= 3) {
            String stateZip = parts[2].trim();
            // Try to extract state and zip
            String[] stateZipParts = stateZip.split("\\s+");
            if (stateZipParts.length >= 1) {
                components.put("state", stateZipParts[0]);
            }
            if (stateZipParts.length >= 2) {
                components.put("zip", stateZipParts[stateZipParts.length - 1]);
            }
        }
        
        return components;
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

    /**
     * Helper method to add enriched data to CommonDataModel
     */
    private void addEnrichedDataToModel(CommonDataModel model, Map<String, Object> enrichedData) {
        // This would need to be implemented based on the actual CommonDataModel structure
        // For now, this is a placeholder method
        try {
            // Add enriched data to model's extended attributes or specific fields
            // Implementation depends on CommonDataModel structure
        } catch (Exception e) {
            // Log error but don't fail the enrichment process
        }
    }
}