package stone.mlx4j.core;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("native")
class MlxDeviceStreamStringNativeTest {
    @Test
    void defaultDeviceAndEqualityFollowMlxIdentity() {
        try (MlxDevice defaultDevice = MlxDevice.defaultDevice();
             MlxDevice cpu = MlxDevice.cpu();
             MlxDevice otherCpu = MlxDevice.of(DeviceType.CPU, 0);
             MlxDevice gpu = MlxDevice.gpu()) {
            assertNotNull(defaultDevice.type());
            assertEquals(0, defaultDevice.index());
            assertTrue(cpu.sameAs(otherCpu));
            assertFalse(cpu.sameAs(gpu));
            assertTrue(cpu.describe().contains("cpu"), cpu.describe());
        }
    }

    @Test
    void streamMetadataDescribesTheDefaultStreams() {
        try (MlxStream cpu = MlxStream.cpu();
             MlxStream otherCpu = MlxStream.cpu();
             MlxStream gpu = MlxStream.gpu();
             MlxDevice cpuDevice = cpu.device()) {
            assertTrue(cpu.sameAs(otherCpu));
            assertFalse(cpu.sameAs(gpu));
            assertEquals(DeviceType.CPU, cpuDevice.type());
            assertEquals(0, cpuDevice.index());
            assertTrue(cpu.index() >= 0);
            assertTrue(cpu.describe().contains("cpu"), cpu.describe());
        }
    }

    @Test
    @SuppressWarnings("try")
    void stringsCopyAndReplaceTheirContents() {
        try (MlxSession session = MlxSession.cpu()) {
            MlxString source = session.string("héllo");
            MlxString target = session.string("placeholder");
            assertEquals("héllo", source.value());
            target.copyFrom(source);
            assertEquals("héllo", target.value());
            target.close();
            target.close();
            assertTrue(target.isClosed());
            assertThrows(IllegalStateException.class, target::value);
        }
    }

    @Test
    void stringsRejectEmbeddedNul() {
        try (MlxSession session = MlxSession.cpu()) {
            assertThrows(IllegalArgumentException.class, () -> session.string("a\0b"));
        }
    }
}
