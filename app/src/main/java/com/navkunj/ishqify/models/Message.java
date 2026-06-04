package com.navkunj.ishqify;

public class Message {

    // @Exclude — local-only field, never written to or read from Firebase
    @com.google.firebase.database.Exclude
    public String key;
    public String sender;
    public String type;
    public String text;
    public String mediaUrl;
    public long time;
    public boolean edited;
    public boolean deleted;

    // New fields — seen status
    public boolean seen;

    // New fields — reply
    public String replyText;
    public String replySender;

    // New fields — reaction
    public String reaction;

    public Message() {
    }

    public Message(String sender,
                   String type,
                   String text,
                   String mediaUrl,
                   long time) {

        this.sender = sender;
        this.type = type;
        this.text = text;
        this.mediaUrl = mediaUrl;
        this.time = time;
        this.edited = false;
        this.deleted = false;
        this.seen = false;
        this.replyText = "";
        this.replySender = "";
        this.reaction = "";
    }
}