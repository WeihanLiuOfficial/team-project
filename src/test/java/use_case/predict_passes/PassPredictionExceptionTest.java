package use_case.predict_passes;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import static org.junit.jupiter.api.Assertions.*;

class PassPredictionExceptionTest {
    @Test
    void messageOnlyConstructorPreservesMessageWithoutCause() {
        PassPredictionException exception = new PassPredictionException("Prediction failed");
        assertEquals("Prediction failed", exception.getMessage());
        assertNull(exception.getCause());
    }

    @Test
    void constructorPreservesOriginalCauseAndMessage() {
        IOException cause = new IOException("Connection lost");
        PassPredictionException exception =
                new PassPredictionException("Prediction failed", cause);
        assertEquals("Prediction failed", exception.getMessage());
        assertSame(cause, exception.getCause());
    }
}
