package net.swordie.webapi.protocol.result

import com.fasterxml.jackson.annotation.JsonProperty

class ErrorResult(errorMessage: String?) {

    @JsonProperty("err_msg")
    private var errorMessage: String? = errorMessage

    fun getErrorMessage(): String? = errorMessage

    fun setErrorMessage(errorMessage: String?) {
        this.errorMessage = errorMessage
    }
}
