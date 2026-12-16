package com.savely.auth.validation;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidator;

public class PasswordValidation 
    implements ConstraintValidator<ValidPassword, String>{
    
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        return value.codePointCount(0, value.length()) >= 15
            && (value.getBytes(StandardCharsets.UTF_8).length <= 72);
        
    }
}
