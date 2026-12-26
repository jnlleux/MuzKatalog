package kz.student.muzkatalog.data.remote

import kz.student.muzkatalog.data.remote.dto.AuthReplyDto
import kz.student.muzkatalog.data.remote.dto.CredentialsDto
import kz.student.muzkatalog.data.remote.dto.NewPasswordDto
import kz.student.muzkatalog.data.remote.dto.ResendDto
import kz.student.muzkatalog.data.remote.dto.SignUpDto
import kz.student.muzkatalog.data.remote.dto.VerifyCodeDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT

/**
 * Supabase Auth: аккаунттар серверде сақталады, растау кодын поштаға сервер өзі жібереді.
 * apikey тақырыбын NetworkModule қосады. Баптау нұсқауы: README, «Поштаға код келуі».
 */
interface SupabaseApi {

    /** Аккаунт жасап, поштаға код жібереді. */
    @POST("auth/v1/signup")
    suspend fun signUp(@Body body: SignUpDto): AuthReplyDto

    @POST("auth/v1/verify")
    suspend fun verifyCode(@Body body: VerifyCodeDto): AuthReplyDto

    @POST("auth/v1/resend")
    suspend fun resendCode(@Body body: ResendDto): Response<Unit>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(@Body body: CredentialsDto): AuthReplyDto

    @PUT("auth/v1/user")
    suspend fun changePassword(@Header("Authorization") bearer: String, @Body body: NewPasswordDto): Response<Unit>

    /** supabase/setup.sql ішіндегі функция. */
    @POST("rest/v1/rpc/delete_my_account")
    suspend fun deleteAccount(@Header("Authorization") bearer: String): Response<Unit>
}
