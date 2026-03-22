package com.yule.admin.dto.order.app;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppOrderCommentRequestDTO {

    private Long orderId;
    private Integer score;
    private String content;
    private String imgUrls;

    @JsonProperty("anonymous")
    private boolean anonymous;
}

