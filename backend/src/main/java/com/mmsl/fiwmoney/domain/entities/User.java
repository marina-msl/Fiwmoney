package com.mmsl.fiwmoney.domain.entities;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    
     private long id;

    private String username;
    private String password;
    private String name;
    private String email;

    private Wallet wallet;

}
