package com.yule.admin.dto.complaint.admin;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ComplaintLogRequestDTO {

    private String content;
    private String attachment;
}

