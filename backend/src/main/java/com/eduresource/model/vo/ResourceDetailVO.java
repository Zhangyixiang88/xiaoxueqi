package com.eduresource.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.util.List;
import java.util.Map;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ResourceDetailVO extends ResourceVO {
    private String fileUrl;
    private String previewUrl;
    private Boolean liked;
    private String textContent;

    // ===== AI 处理相关字段 =====
    /** 转写状态: NONE / PENDING / PROCESSING / COMPLETED / FAILED */
    private String transcriptStatus;
    /** 总结状态: NONE / PENDING / PROCESSING / COMPLETED / FAILED */
    private String summaryStatus;
    /** 转写全文文本 */
    private String transcriptText;
    /** 转写分段（含时间戳） */
    private List<Map<String, Object>> transcriptSegments;
    /** AI内容总结 */
    private String aiSummary;
    /** 总结失败错误信息 */
    private String summaryErrorMessage;
}
