package com.ulitmail;

import java.io.Serializable;

public class EmailMessage implements Serializable {
    public String id;
    public String from;
    public String fromAddress; // 兼容 StorageManager.java 的调用
    public String subject;
    public String intro;
    public String createdAt;

    public EmailMessage(String id, String from, String subject, String intro, String createdAt) {
        this.id = id;
        this.from = from;
        this.fromAddress = from; // 保持 fromAddress 与 from 同步
        this.subject = subject;
        this.intro = intro;
        this.createdAt = createdAt;
    }
}
