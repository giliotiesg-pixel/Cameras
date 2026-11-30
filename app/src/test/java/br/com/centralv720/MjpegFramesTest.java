package br.com.centralv720;

import org.junit.Test;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import static org.junit.Assert.*;

public class MjpegFramesTest {
    @Test public void readsTwoFramesSeparatedByHeaders() throws Exception {
        byte[] stream={1,2,(byte)255,(byte)216,3,(byte)255,(byte)217,4,5,(byte)255,(byte)216,6,(byte)255,(byte)217};
        ByteArrayInputStream in=new ByteArrayInputStream(stream);
        assertArrayEquals(new byte[]{(byte)255,(byte)216,3,(byte)255,(byte)217},MjpegFrames.next(in));
        assertArrayEquals(new byte[]{(byte)255,(byte)216,6,(byte)255,(byte)217},MjpegFrames.next(in));
        assertNull(MjpegFrames.next(in));
    }
    @Test(expected=IOException.class) public void rejectsTruncatedFrame() throws Exception {
        MjpegFrames.next(new ByteArrayInputStream(new byte[]{(byte)255,(byte)216,1}));
    }
    @Test(expected=IOException.class) public void rejectsOversizedFrame() throws Exception {
        byte[] data=new byte[MjpegFrames.MAX_FRAME+1];data[0]=(byte)255;data[1]=(byte)216;
        MjpegFrames.next(new ByteArrayInputStream(data));
    }
}
