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
package jetbrains.exodus.benchmark.lmdb;

import jetbrains.exodus.benchmark.TokyoCabinetBenchmark;
import org.junit.rules.TemporaryFolder;
import org.lmdbjava.*;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.TearDown;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;

abstract class JMH_LMDBTokyoCabinetBenchmarkBase {

    private static final int MAP_SIZE = 1024 * 1024 * 1024;
    private static final byte[][] successiveKeys = TokyoCabinetBenchmark.getSuccessiveByteArrays(TokyoCabinetBenchmark.KEYS_COUNT);
    static final byte[][] randomKeys = TokyoCabinetBenchmark.getRandomByteArrays(TokyoCabinetBenchmark.KEYS_COUNT);

    private TemporaryFolder temporaryFolder;
    Env<ByteBuffer> env;
    Dbi<ByteBuffer> db;
    ByteBuffer keyBuffer;
    ByteBuffer valueBuffer;

    public void setup() throws IOException {
        TokyoCabinetBenchmark.shuffleKeys(randomKeys);
        temporaryFolder = new TemporaryFolder();
        temporaryFolder.create();
        final File testsDirectory = temporaryFolder.newFolder("data");
        env = Env.create()
                .setMapSize(MAP_SIZE)
                .setMaxDbs(1)
                .open(testsDirectory, EnvFlags.MDB_NOSYNC, EnvFlags.MDB_WRITEMAP);
        db = env.openDbi((String) null, DbiFlags.MDB_CREATE);
        keyBuffer = ByteBuffer.allocateDirect(env.getMaxKeySize());
        valueBuffer = ByteBuffer.allocateDirect(env.getMaxKeySize());
    }

    @TearDown(Level.Invocation)
    public void tearDown() {
        if (db != null) {
            db.close();
            db = null;
        }
        if (env != null) {
            env.close();
            env = null;
        }
        if (temporaryFolder != null) {
            temporaryFolder.delete();
        }
    }

    void writeSuccessiveKeys() {
        writeKeys(successiveKeys);
    }

    void writeKeys(final byte[][] keys) {
        try (Txn<ByteBuffer> txn = env.txnWrite()) {
            try (Cursor<ByteBuffer> c = db.openCursor(txn)) {
                for (final byte[] key : keys) {
                    c.put(wrap(keyBuffer, key), wrap(valueBuffer, key));
                }
            }
            txn.commit();
        }
    }

    static ByteBuffer wrap(final ByteBuffer buffer, final byte[] bytes) {
        buffer.clear();
        buffer.put(bytes).flip();
        return buffer;
    }
}
