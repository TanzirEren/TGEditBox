package com.tg.edit.box.jxs;

import org.drinkless.tdlib.TdApi;
public class Asset {
    public static final int VIDEO = 1, AUDIO = 2, PHOTO = 3, FILE = 4, MOTION = 5;
    public long chatId, messageId, size;
    public int type, fileId, thumbFileId, duration, date;
    public String name = "", caption = "";
    public boolean forwarded, selected;
    public String chatTitle = "";
    public String key() { return chatId + ":" + messageId; }

    public String ext() { int i = name.lastIndexOf('.'); return i < 0 ? "" : name.substring(i + 1).toLowerCase(); }
    /** 0 none, 1 image, 2 video, 3 audio */
    public int previewKind() {
        if (type == PHOTO) return 1;
        if (type == VIDEO || type == MOTION) return 2;
        if (type == AUDIO) return 3;
        String e = ext();
        if (e.matches("png|jpg|jpeg|webp|gif|bmp")) return 1;
        if (e.matches("mp4|mov|webm|mkv|3gp|m4v")) return 2;
        if (e.matches("mp3|wav|ogg|m4a|aac|flac|opus")) return 3;
        return 0;
    }
    public int icon() {
        switch (type) {
            case VIDEO: return R.drawable.ic_video;
            case AUDIO: return R.drawable.ic_music;
            case PHOTO: return R.drawable.ic_image;
            case MOTION: return R.drawable.ic_motion;
            default: return R.drawable.ic_file;
        }
    }
    private static long sz(TdApi.File f) { return Math.max(f.size, f.expectedSize); }

    public static Asset from(TdApi.Message m) {
        TdApi.MessageContent c = m.content;
        Asset a = new Asset();
        a.chatId = m.chatId; a.messageId = m.id; a.date = m.date; a.forwarded = m.forwardInfo != null;
        if (c instanceof TdApi.MessageVideo) {
            TdApi.MessageVideo v = (TdApi.MessageVideo) c;
            a.type = VIDEO; a.fileId = v.video.video.id; a.size = sz(v.video.video); a.duration = v.video.duration;
            a.name = nz(v.video.fileName, "video_" + m.id + ".mp4");
            if (v.video.thumbnail != null) a.thumbFileId = v.video.thumbnail.file.id;
            a.caption = v.caption.text;
        } else if (c instanceof TdApi.MessageAudio) {
            TdApi.MessageAudio x = (TdApi.MessageAudio) c;
            a.type = AUDIO; a.fileId = x.audio.audio.id; a.size = sz(x.audio.audio); a.duration = x.audio.duration;
            a.name = nz(x.audio.fileName, "audio_" + m.id + ".mp3");
            if (x.audio.albumCoverThumbnail != null) a.thumbFileId = x.audio.albumCoverThumbnail.file.id;
            a.caption = x.caption.text;
        } else if (c instanceof TdApi.MessagePhoto) {
            TdApi.MessagePhoto p = (TdApi.MessagePhoto) c;
            TdApi.PhotoSize[] s = p.photo.sizes;
            if (s.length == 0) return null;
            TdApi.PhotoSize big = s[s.length - 1];
            a.type = PHOTO; a.fileId = big.photo.id; a.size = sz(big.photo); a.thumbFileId = s[0].photo.id;
            a.name = "photo_" + m.id + ".jpg"; a.caption = p.caption.text;
        } else if (c instanceof TdApi.MessageDocument) {
            TdApi.MessageDocument d = (TdApi.MessageDocument) c;
            a.type = FILE; a.fileId = d.document.document.id; a.size = sz(d.document.document);
            a.name = nz(d.document.fileName, "file_" + m.id);
            if (d.document.thumbnail != null) a.thumbFileId = d.document.thumbnail.file.id;
            a.caption = d.caption.text;
        } else if (c instanceof TdApi.MessageAnimation) {
            TdApi.MessageAnimation x = (TdApi.MessageAnimation) c;
            a.type = MOTION; a.fileId = x.animation.animation.id; a.size = sz(x.animation.animation); a.duration = x.animation.duration;
            a.name = nz(x.animation.fileName, "motion_" + m.id + ".mp4");
            if (x.animation.thumbnail != null) a.thumbFileId = x.animation.thumbnail.file.id;
            a.caption = x.caption.text;
        } else return null;
        return a;
    }
    private static String nz(String s, String d) { return s == null || s.isEmpty() ? d : s; }
}
