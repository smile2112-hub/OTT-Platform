package com.cdac.flowflix.storage;

import java.io.IOException;
import java.io.InputStream;

public interface VideoStorage {

    long getVideoSize(String filename) throws IOException;

    InputStream getVideoStream(String filename, long start, long end) throws IOException;
}
