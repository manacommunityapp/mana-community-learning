package com.manacommunity.academy.education.support;

import com.manacommunity.common.security.AesGcmEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component("educationFieldEncryptionService")
@RequiredArgsConstructor
public class EducationFieldEncryptionService {

    @Autowired(required = false)
    private AesGcmEncryptionService aesGcm;

    public String encrypt(String raw) {
        if (raw == null) return null;
        return aesGcm != null ? aesGcm.encrypt(raw) : raw;
    }

    public String decrypt(String enc) {
        if (enc == null) return null;
        return aesGcm != null ? aesGcm.decrypt(enc) : enc;
    }
}
