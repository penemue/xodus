/**
 * Copyright 2022 - 2026 Vyacheslav Lukianov
 * Copyright 2010 - 2022 JetBrains s.r.o.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package jetbrains.exodus.entitystore.replication

import org.reactivestreams.Publisher
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import software.amazon.awssdk.http.SdkHttpFullRequest
import software.amazon.awssdk.http.SdkHttpMethod
import software.amazon.awssdk.http.SdkHttpResponse
import software.amazon.awssdk.http.async.AsyncExecuteRequest
import software.amazon.awssdk.http.async.SdkAsyncHttpClient
import software.amazon.awssdk.http.async.SdkAsyncHttpResponseHandler
import software.amazon.awssdk.http.async.SdkHttpContentPublisher
import software.amazon.awssdk.utils.BinaryUtils
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.*
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicBoolean

internal val noBytes = ByteArray(size = 0)

fun SdkAsyncHttpClient.postRequest(path: String, params: Map<String, String>, host: String, port: Int = 8062): ByteArray {
    val future = CompletableFuture<ByteArray>()
    val request = with(SdkHttpFullRequest.builder()) {
        protocol("http")
        host(host)
        port(port)
        method(SdkHttpMethod.POST)
        encodedPath(path)
        params.forEach {
            putRawQueryParameter(it.key, it.value)
        }
        putHeader("Host", "$host:$port")
    }.build()

    val streamReceived = AtomicBoolean()
    val responseHandler = object : SdkAsyncHttpResponseHandler {

        override fun onHeaders(headers: SdkHttpResponse) {
            if (headers.statusCode() != 200) {
                future.completeExceptionally(IllegalStateException("unexpected status code ${headers.statusCode()}"))
            }
        }

        override fun onStream(stream: Publisher<ByteBuffer>) {
            streamReceived.set(true)
            stream.subscribe(object : Subscriber<ByteBuffer> {
                private val baos = ByteArrayOutputStream()

                override fun onSubscribe(s: Subscription) = s.request(Long.MAX_VALUE)

                override fun onNext(bb: ByteBuffer) = baos.write(BinaryUtils.copyBytesFrom(bb))

                override fun onError(t: Throwable) {
                    future.completeExceptionally(t)
                }

                override fun onComplete() {
                    future.complete(baos.toByteArray())
                }
            })
        }

        override fun onError(error: Throwable) {
            future.completeExceptionally(error)
        }
    }

    execute(
        AsyncExecuteRequest.builder()
            .request(request)
            .requestContentPublisher(EmptyRequestProvider)
            .responseHandler(responseHandler)
            .build()
    ).whenComplete { _, t ->
        when {
            t != null -> future.completeExceptionally(t)
            !streamReceived.get() -> future.completeExceptionally(IllegalStateException("no content"))
        }
    }
    return future.get()
}

internal object EmptyRequestProvider : SdkHttpContentPublisher {
    override fun contentLength(): Optional<Long> = Optional.of(0L)

    override fun subscribe(s: Subscriber<in ByteBuffer>) {
        s.onSubscribe(object : Subscription {
            override fun request(n: Long) {
                s.onNext(ByteBuffer.wrap(noBytes))
                s.onComplete()
            }

            override fun cancel() {}
        })
    }
}
