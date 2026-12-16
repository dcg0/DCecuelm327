package com.fr3ts0n.ecu;

import com.fr3ts0n.pvs.PvList;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InvalidClassException;
import java.io.ObjectOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SafeObdObjectInputStreamTest
{
    @Test
    void readsTheExistingMeasurementStreamShape() throws Exception
    {
        PvList pids = new PvList();
        EcuDataPv rpm = new EcuDataPv();
        rpm.put(EcuDataPv.FIELDS[EcuDataPv.FID_PID], 12);
        rpm.put(EcuDataPv.FIELDS[EcuDataPv.FID_DESCRIPT], "Engine speed");
        rpm.put(EcuDataPv.FIELDS[EcuDataPv.FID_VALUE], 850.5d);
        rpm.put(EcuDataPv.FIELDS[EcuDataPv.FID_UNITS], "rpm");
        pids.put(rpm.getKeyValue(), rpm);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes))
        {
            output.writeInt(1);
            output.writeObject(pids);
            output.writeObject(new PvList());
            output.writeObject(new PvList());
            output.writeObject(new PvList());
        }

        try (SafeObdObjectInputStream input = new SafeObdObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())))
        {
            assertEquals(1, input.readInt());
            PvList restored = assertInstanceOf(PvList.class, input.readObject());
            EcuDataPv restoredRpm = assertInstanceOf(EcuDataPv.class, restored.get(12));
            assertEquals("Engine speed", restoredRpm.get(EcuDataPv.FID_DESCRIPT));
            assertEquals(850.5d, restoredRpm.get(EcuDataPv.FID_VALUE));
            assertInstanceOf(PvList.class, input.readObject());
            assertInstanceOf(PvList.class, input.readObject());
            assertInstanceOf(PvList.class, input.readObject());
            assertEquals(-1, input.read());
        }
    }

    @Test
    void allowsThePluginPvClassSerializedByTheAndroidApp()
    {
        assertTrue(SafeObdObjectInputStream.isAllowedClassName(
                "com.fr3ts0n.ecu.gui.androbd.PluginDataPv"));
    }

    @Test
    void rejectsUnrelatedSerializableClasses() throws Exception
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes))
        {
            output.writeObject(new File("unexpected"));
        }

        try (SafeObdObjectInputStream input = new SafeObdObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())))
        {
            InvalidClassException exception = assertThrows(InvalidClassException.class, input::readObject);
            assertTrue(exception.getMessage().contains("java.io.File"));
        }
    }

    @Test
    void rejectsOversizedArraysBeforeAllocation() throws Exception
    {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream output = new ObjectOutputStream(bytes))
        {
            output.writeObject(new byte[100_001]);
        }

        try (SafeObdObjectInputStream input = new SafeObdObjectInputStream(new ByteArrayInputStream(bytes.toByteArray())))
        {
            assertThrows(InvalidClassException.class, input::readObject);
        }
    }
}
