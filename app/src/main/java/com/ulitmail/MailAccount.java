package com.ulitmail;

import java.io.Serializable;

public class MailAccount implements Serializable {
    public String id;
    public String address;
    public String password;
    public String token;

    public MailAccount(String id, String address, String password, String token) {
        this.id = id;
        this.address = address;
        this.password = password;
        this.token = token;
    }
}
