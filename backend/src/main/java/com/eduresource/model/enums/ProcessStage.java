package com.eduresource.model.enums;

import lombok.Getter;

@Getter
public enum ProcessStage {
    AUDIO_EXTRACT(0, "AUDIO_EXTRACT", "Audio-Video Separation", "audio_extract"),
    AUDIO_PROCESS(1, "AUDIO_PROCESS", "Audio Processing", "audio_process"),
    SPEECH_TO_TEXT(2, "SPEECH_TO_TEXT", "Speech to Text", "speech_to_text"),
    SUMMARY_GENERATE(3, "SUMMARY_GENERATE", "Summary Generation", "summary_generate");

    private final int order;
    private final String dbValue;
    private final String displayName;
    private final String code;

    ProcessStage(int order, String dbValue, String displayName, String code) {
        this.order = order;
        this.dbValue = dbValue;
        this.displayName = displayName;
        this.code = code;
    }
}
