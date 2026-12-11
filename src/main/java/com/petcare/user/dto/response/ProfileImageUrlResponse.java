
package com.petcare.user.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ProfileImageUrlResponse {

    private String imageUrl;
    private long expiresInSeconds;
}
