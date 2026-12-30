package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.text;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;

import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

public final class SectorCodec {

    private static final String TYPE_NUMBER = "NUMBER";
    private static final String TYPE_BOOLEAN = "BOOLEAN";
    private static final String TYPE_STRING = "STRING";
    private static final String TYPE_BYTE = "BYTE";

    private SectorCodec() {}

    public static JsonObject encode(AstraValue value) {
        if (value == null || value.isNull()) {
            return null;
        }

        String type;
        byte[] rawBytes;

        if (value instanceof AstraValue.NumberValue) {
            double numeric = ((AstraValue.NumberValue) value).value().doubleValue();
            if (!Double.isFinite(numeric)) {
                return null;
            }
            type = TYPE_NUMBER;
            rawBytes = ByteBuffer.allocate(8).putDouble(numeric).array();
        } else if (value instanceof AstraValue.BoolValue) {
            type = TYPE_BOOLEAN;
            rawBytes = new byte[] { ((AstraValue.BoolValue) value).value() ? (byte) 1 : (byte) 0 };
        } else if (value instanceof AstraValue.TextValue) {
            type = TYPE_STRING;
            rawBytes = ((AstraValue.TextValue) value).value().getBytes(StandardCharsets.UTF_8);
        } else if (value instanceof AstraValue.BytesValue) {
            type = TYPE_BYTE;
            rawBytes = ((AstraValue.BytesValue) value).data();
        } else {
            return null;
        }

        JsonObject sector = new JsonObject();
        sector.addProperty("type", type);
        sector.addProperty("data", Base64.getEncoder().encodeToString(rawBytes));
        return sector;
    }

    public static AstraValue decode(JsonElement element, GateDataManager manager) {
        if (element == null || !element.isJsonObject()) {
            return null;
        }

        JsonObject sector = element.getAsJsonObject();
        JsonElement typeEl = manager.getElement(sector, "type");
        JsonElement dataEl = manager.getElement(sector, "data");

        if (typeEl == null || !typeEl.isJsonPrimitive() || !typeEl.getAsJsonPrimitive().isString()) {
            return null;
        }
        if (dataEl == null || !dataEl.isJsonPrimitive() || !dataEl.getAsJsonPrimitive().isString()) {
            return null;
        }

        String type = typeEl.getAsString().trim().toUpperCase(Locale.ROOT);
        byte[] rawBytes;
        try {
            rawBytes = Base64.getDecoder().decode(dataEl.getAsString());
        } catch (IllegalArgumentException ex) {
            return null;
        }

        switch (type) {
            case TYPE_NUMBER: {
                if (rawBytes.length != 8) {
                    return null;
                }
                double numeric = ByteBuffer.wrap(rawBytes).getDouble();
                if (!Double.isFinite(numeric)) {
                    return null;
                }
                return new AstraValue.NumberValue(BigDecimal.valueOf(numeric));
            }
            case TYPE_BOOLEAN: {
                if (rawBytes.length != 1 || (rawBytes[0] != 0 && rawBytes[0] != 1)) {
                    return null;
                }
                return new AstraValue.BoolValue(rawBytes[0] == 1);
            }
            case TYPE_STRING: {
                return new AstraValue.TextValue(new String(rawBytes, StandardCharsets.UTF_8));
            }
            case TYPE_BYTE: {
                return new AstraValue.BytesValue(rawBytes);
            }
            default:
                return null;
        }
    }
}
