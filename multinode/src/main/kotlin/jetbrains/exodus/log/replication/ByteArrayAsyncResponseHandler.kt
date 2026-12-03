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
package jetbrains.exodus.log.replication

import io.github.oshai.kotlinlogging.KotlinLogging
import org.reactivestreams.Subscriber
import org.reactivestreams.Subscription
import software.amazon.awssdk.core.async.AsyncResponseTransformer
import software.amazon.awssdk.core.async.SdkPublisher
import software.amazon.awssdk.utils.FunctionalUtils.invokeSafely
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.atomic.AtomicInteger

internal class ByteArrayAsyncResponseHandler<R>(val output: ByteArray, private val offset: Int) : AsyncResponseTransformer<R, Int> {

    companion object {
        private val logger = KotlinLogging.logger {}
    }

    val written = AtomicInteger()
    @Volatile
    private var response: R? = null
    @Volatile
    private var future = CompletableFuture<Int>()

    override fun prepare(): CompletableFuture<Int> = CompletableFuture<Int>().also { future = it }

    override fun onResponse(response: R) {
        this.response = response
    }

    override fun onStream(publisher: SdkPublisher<ByteBuffer>) {
        written.set(0)
        publisher.subscribe(ByteArraySubscriber(offset))
    }

    override fun exceptionOccurred(throwable: Throwable) {
        future.completeExceptionally(throwable)
    }

    private fun ByteBuffer.copyBytes(output: ByteArray, offset: Int, length: Int) {
        if (hasArray()) {
            System.arraycopy(
                    array(),
                    arrayOffset() + position(),
                    output,
                    offset,
                    length
            )
        }
        asReadOnlyBuffer().get(output, offset, length)
    }

    private inner class ByteArraySubscriber(val offset: Int) : Subscriber<ByteBuffer> {

        private lateinit var subscription: Subscription

        override fun onSubscribe(s: Subscription) {
            subscription = s
            s.request(1)
        }

        override fun onNext(byteBuffer: ByteBuffer) {
            val length = byteBuffer.remaining()
            val prevLength = written.getAndAdd(length)
            val outputLength = output.size
            if (prevLength <= outputLength) {
                val maxLength = minOf(outputLength - prevLength, length)
                invokeSafely {
                    byteBuffer.copyBytes(output, offset + prevLength, maxLength)
                }
            } else {
                logger.warn { "Data buffer overrun, drop ${prevLength - outputLength} bytes" }
            }
            subscription.request(1)
        }

        override fun onError(throwable: Throwable) {
            future.completeExceptionally(throwable)
        }

        override fun onComplete() {
            future.complete(written.get())
        }
    }
}