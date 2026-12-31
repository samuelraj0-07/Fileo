package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

const val DRIVE_FILE_FIELDS =
    "id,name,mimeType,size,modifiedTime,thumbnailLink,webViewLink,webContentLink,iconLink,driveId,capabilities(canEdit,canAddChildren,canDelete,canRename,canDownload,canTrash)"

const val DRIVE_LIST_FIELDS = "nextPageToken,files($DRIVE_FILE_FIELDS)"

interface GoogleDriveApiService {
    @GET("drive/v3/files")
    suspend fun listFiles(
        @Header("Authorization") authHeader: String? = null,
        @Query("q") query: String,
        @Query("fields") fields: String = DRIVE_LIST_FIELDS,
        @Query("pageSize") pageSize: Int = 100,
        @Query("pageToken") pageToken: String? = null,
        @Query("orderBy") orderBy: String = "folder,name",
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true,
        @Query("includeItemsFromAllDrives") includeItemsFromAllDrives: Boolean = true,
        @Query("key") apiKey: String? = null
    ): DriveFilesListResponse

    @POST("drive/v3/files")
    suspend fun createFolder(
        @Header("Authorization") authHeader: String,
        @Body body: CreateFolderRequest,
        @Query("fields") fields: String = DRIVE_FILE_FIELDS,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): DriveFileDto

    @Multipart
    @POST("upload/drive/v3/files")
    suspend fun uploadFileMultipart(
        @Header("Authorization") authHeader: String,
        @Part("metadata") metadata: RequestBody,
        @Part file: MultipartBody.Part,
        @Query("uploadType") uploadType: String = "multipart",
        @Query("fields") fields: String = DRIVE_FILE_FIELDS,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): DriveFileDto

    @PATCH("drive/v3/files/{fileId}")
    suspend fun updateFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Body body: UpdateFileRequest,
        @Query("fields") fields: String = DRIVE_FILE_FIELDS,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    ): DriveFileDto

    @DELETE("drive/v3/files/{fileId}")
    suspend fun deleteFile(
        @Header("Authorization") authHeader: String,
        @Path("fileId") fileId: String,
        @Query("supportsAllDrives") supportsAllDrives: Boolean = true
    )

    companion object {
        private const val BASE_URL = "https://www.googleapis.com/"

        fun create(): GoogleDriveApiService {
            // Deliberately no HTTP request/header/URL logging interceptor so API keys and OAuth tokens are never logged.
            val okHttp = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttp)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(GoogleDriveApiService::class.java)
        }
    }
}
