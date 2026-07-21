package com.blog.springblog.dto;

/**
 * 게시글 작성/수정 시 사용하는 DTO
 * - 폼 데이터와 파일 업로드를 처리
 */
public class PostFormDto {

    private String title;
    private String content;
    private String category;

    public PostFormDto() {}

    public PostFormDto(String title, String content, String category) {
        this.title = title;
        this.content = content;
        this.category = category;
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
