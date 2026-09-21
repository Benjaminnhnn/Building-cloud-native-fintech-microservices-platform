package com.fintech.common.util;

import java.util.UUID;

public final class IdGenerator {

    private IdGenerator() {
    }

    public static String generateUuid() {
        return UUID.randomUUID().toString();
    }
    
    // In a real scenario, use a library like java-ulid for ULIDs.
    public static String generateUlid() {
        return generateUuid().replace("-", ""); 
    }
}
