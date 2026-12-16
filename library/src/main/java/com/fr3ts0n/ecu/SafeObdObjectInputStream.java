/*
 * (C) Copyright 2026 by fr3ts0n / DC-ELM327 contributors
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 */
package com.fr3ts0n.ecu;

import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Object stream restricted to the model classes used by saved OBD measurements.
 * This preserves the existing .obd format while rejecting unrelated serialized
 * classes supplied through imported content URIs.
 */
public class SafeObdObjectInputStream extends ObjectInputStream
{
    private static final long MAX_ARRAY_LENGTH = 100_000L;
    private static final long MAX_GRAPH_DEPTH = 64L;
    private static final long MAX_REFERENCES = 100_000L;

    public SafeObdObjectInputStream(java.io.InputStream input) throws IOException
    {
        super(input);
        installResourceFilter();
    }

    @Override
    protected Class<?> resolveClass(ObjectStreamClass descriptor) throws IOException, ClassNotFoundException
    {
        String className = descriptor.getName();
        if (!isAllowedClassName(className))
        {
            throw new InvalidClassException("Unexpected class in OBD file", className);
        }
        return super.resolveClass(descriptor);
    }

    @Override
    protected Class<?> resolveProxyClass(String[] interfaces) throws IOException
    {
        throw new InvalidClassException("Proxy classes are not supported in OBD files");
    }

    /**
     * Install the JEP 290 resource filter when the runtime provides it. Reflection
     * keeps this class loadable on older Android releases where the API is absent.
     */
    private void installResourceFilter() throws IOException
    {
        try
        {
            Class<?> filterType = Class.forName("java.io.ObjectInputFilter");
            Class<?> infoType = Class.forName("java.io.ObjectInputFilter$FilterInfo");
            Class<?> statusType = Class.forName("java.io.ObjectInputFilter$Status");
            Method serialClassMethod = infoType.getMethod("serialClass");
            Method arrayLengthMethod = infoType.getMethod("arrayLength");
            Method depthMethod = infoType.getMethod("depth");
            Method referencesMethod = infoType.getMethod("references");
            Method streamBytesMethod = infoType.getMethod("streamBytes");
            Method setFilterMethod = ObjectInputStream.class.getMethod("setObjectInputFilter", filterType);
            Object rejected = statusType.getField("REJECTED").get(null);
            Object undecided = statusType.getField("UNDECIDED").get(null);

            InvocationHandler handler = (proxy, method, args) -> {
                if ("checkInput".equals(method.getName()) && args != null && args.length == 1)
                {
                    Object info = args[0];
                    Class<?> serialClass = (Class<?>) serialClassMethod.invoke(info);
                    long arrayLength = ((Number) arrayLengthMethod.invoke(info)).longValue();
                    long depth = ((Number) depthMethod.invoke(info)).longValue();
                    long references = ((Number) referencesMethod.invoke(info)).longValue();
                    long streamBytes = ((Number) streamBytesMethod.invoke(info)).longValue();

                    if (arrayLength > MAX_ARRAY_LENGTH
                            || depth > MAX_GRAPH_DEPTH
                            || references > MAX_REFERENCES
                            || streamBytes > 64L * 1024L * 1024L
                            || (serialClass != null && !isAllowedClassName(serialClass.getName())))
                    {
                        return rejected;
                    }
                    return undecided;
                }
                if ("toString".equals(method.getName())) return "SafeObdObjectInputFilter";
                if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                if ("equals".equals(method.getName())) return proxy == args[0];
                return null;
            };
            Object filter = Proxy.newProxyInstance(filterType.getClassLoader(), new Class<?>[]{filterType}, handler);
            setFilterMethod.invoke(this, filter);
        }
        catch (ClassNotFoundException | NoSuchMethodException e)
        {
            // Older Android runtimes do not expose ObjectInputFilter.
        }
        catch (ReflectiveOperationException | IllegalArgumentException e)
        {
            throw new IOException("Unable to install OBD deserialization limits", e);
        }
    }

    static boolean isAllowedClassName(String descriptorName)
    {
        String className = descriptorName;
        while (className.startsWith("["))
        {
            className = className.substring(1);
        }

        if (className.length() == 1)
        {
            return "BCDFIJSZ".contains(className);
        }

        if (className.startsWith("L") && className.endsWith(";"))
        {
            className = className.substring(1, className.length() - 1).replace('/', '.');
        }

        if (className.startsWith("com.fr3ts0n.ecu.") || className.startsWith("com.fr3ts0n.pvs."))
        {
            return true;
        }

        switch (className)
        {
            case "java.lang.String":
            case "java.lang.Object":
            case "java.lang.Number":
            case "java.lang.Enum":
            case "java.lang.Boolean":
            case "java.lang.Byte":
            case "java.lang.Character":
            case "java.lang.Double":
            case "java.lang.Float":
            case "java.lang.Integer":
            case "java.lang.Long":
            case "java.lang.Short":
            case "java.util.ArrayList":
            case "java.util.Arrays$ArrayList":
            case "java.util.Collections$SynchronizedMap":
            case "java.util.Collections$SynchronizedCollection":
            case "java.util.Collections$SynchronizedList":
            case "java.util.Collections$SynchronizedSet":
            case "java.util.HashMap":
            case "java.util.HashSet":
            case "java.util.LinkedHashMap":
            case "java.util.LinkedHashSet":
            case "java.util.LinkedList":
            case "java.util.Map$Entry":
            case "java.util.TreeMap":
            case "java.util.TreeSet":
                return true;
            default:
                return false;
        }
    }
}
