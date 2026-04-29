package com.legalai.rag;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VectorDocument {
    private String id;
    private String title;
    private String content;
    private String category;
    private String type;
    private List<String> tags;
    private float[] embedding;
}
