package com.erp.platform.infrastructure.storage;

public interface StoragePort {

    /** Returns a URL the client should use to PUT the file bytes. */
    String presignedPut(String s3Key, String contentType);

    /** Returns a URL the client should use to GET the file (15 min expiry). */
    String presignedGet(String s3Key);

    /** Removes the object from storage. */
    void delete(String s3Key);
}
