package com.ulitmail;

import java.io.Serializable;

public class EmailMessage implements Serializable {
    public String id;
    public String fromAddress;
    public String subject;
    public String intro;
    public String createdAt;

    public EmailMessage(String id, String fromAddress, String subject, String intro, String createdAt) {
        this.id = id;
        this.fromAddress = fromAddress;
        this.subject = subject;
        this.intro = intro;
        this.createdAt = createdAt;
    }
}
