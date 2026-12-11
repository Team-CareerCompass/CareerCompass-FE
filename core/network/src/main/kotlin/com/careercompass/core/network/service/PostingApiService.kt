package com.careercompass.core.network.service

import com.careercompass.core.network.dto.PostingDetailDto
import com.careercompass.core.network.dto.PostingListDto
import com.careercompass.core.network.model.BaseResponse
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** API_SPEC v0.1 §5 — `/postings`. */
public interface PostingApiService {
    /**
     * `GET /postings` — 배열 파라미터는 명세 표기(`boardIds[]`·`types[]`)를 그대로 쓴다.
     * null 인 쿼리는 Retrofit 이 생략한다.
     *
     * @param q 검색어. 서버가 제목과 파싱 키워드를 대소문자 무시 부분 문자열로 뒤진다(원문은 뒤지지 않는다).
     * @param dueFrom 마감일 하한(`yyyy-MM-dd`, 그날 포함). 형식이 틀리면 서버가 400 `INVALID_INPUT` 을 낸다.
     * @param dueTo 마감일 상한(`yyyy-MM-dd`, 그날 포함). [dueFrom] 과 한쪽만 실어도 된다.
     * @param includeNoDueDate 마감일 없는 공고를 넣는가. 생략하면 서버 기본값(true)이다.
     * @param includeExpired 오늘(서버 기준 Asia/Seoul) 이전 마감을 넣는가. 범위([dueFrom]·[dueTo])가 하나라도
     *  실리면 서버가 이 값을 보지 않는다. 생략하면 false 다.
     */
    @GET("postings")
    public suspend fun getPostings(
        @Query("boardIds[]") boardIds: List<Long>?,
        @Query("types[]") types: List<String>?,
        @Query("minScore") minScore: Int?,
        @Query("unreadOnly") unreadOnly: Boolean?,
        @Query("q") q: String?,
        @Query("dueFrom") dueFrom: String?,
        @Query("dueTo") dueTo: String?,
        @Query("includeNoDueDate") includeNoDueDate: Boolean?,
        @Query("includeExpired") includeExpired: Boolean?,
        @Query("sort") sort: String,
        @Query("cursor") cursor: String?,
        @Query("limit") limit: Int,
    ): BaseResponse<PostingListDto>

    @GET("postings/{id}")
    public suspend fun getPostingDetail(
        @Path("id") id: Long,
    ): BaseResponse<PostingDetailDto>

    @POST("postings/{id}/bookmark")
    public suspend fun addBookmark(
        @Path("id") id: Long,
    ): BaseResponse<Unit>

    @DELETE("postings/{id}/bookmark")
    public suspend fun removeBookmark(
        @Path("id") id: Long,
    ): BaseResponse<Unit>

    @POST("postings/{id}/read")
    public suspend fun markRead(
        @Path("id") id: Long,
    ): BaseResponse<Unit>
}
