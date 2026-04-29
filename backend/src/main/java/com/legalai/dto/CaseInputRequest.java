package com.legalai.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CaseInputRequest {
    @NotBlank(message = "请提供案件标题")
    @Size(max = 200, message = "标题长度不能超过200字")
    private String title;

    @NotBlank(message = "请输入案情描述")
    @Size(min = 20, max = 5000, message = "案情描述需在20-5000字之间")
    private String caseDescription;

    private String caseType;

    private String relevantParties;

    private String additionalContext;
}
