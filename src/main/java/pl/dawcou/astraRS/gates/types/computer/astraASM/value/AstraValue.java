package pl.dawcou.astraRS.gates.types.computer.astraASM.value;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;

public sealed interface AstraValue
        permits AstraValue.NullValue, AstraValue.BoolValue, AstraValue.NumberValue, AstraValue.TextValue, AstraValue.BytesValue {

    // ----- Typy wartości -----

    final class NullValue implements AstraValue {
        public static final NullValue INSTANCE = new NullValue();

        private NullValue() {}
    }

    record BoolValue(boolean value) implements AstraValue {}

    record NumberValue(BigDecimal value) implements AstraValue {
            public NumberValue(BigDecimal value) {
                this.value = Objects.requireNonNull(value, "value");
            }

            public static NumberValue of(long value) {
                return new NumberValue(BigDecimal.valueOf(value));
            }

            public static NumberValue of(double value) {
                return new NumberValue(BigDecimal.valueOf(value));
            }
        }

    record TextValue(String value) implements AstraValue {
            public TextValue(String value) {
                this.value = Objects.requireNonNull(value, "value");
            }
        }

    record BytesValue(byte[] data) implements AstraValue {
            public BytesValue(byte[] data) {
                Objects.requireNonNull(data, "data");
                this.data = Arrays.copyOf(data, data.length);
            }

            @Override
            public byte[] data() {
                return Arrays.copyOf(data, data.length);
            }
        }

    // ----- Granica JSON -----

    static AstraValue fromJson(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return NullValue.INSTANCE;
        }
        if (element.isJsonPrimitive()) {
            JsonPrimitive primitive = element.getAsJsonPrimitive();
            if (primitive.isBoolean()) {
                return new BoolValue(primitive.getAsBoolean());
            }
            if (primitive.isNumber()) {
                return new NumberValue(primitive.getAsBigDecimal());
            }
            return new TextValue(primitive.getAsString());
        }
        if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            if (obj.size() == 1 && obj.has("__bytes__") && obj.get("__bytes__").isJsonPrimitive()) {
                byte[] decoded = Base64.getDecoder().decode(obj.get("__bytes__").getAsString());
                return new BytesValue(decoded);
            }
            return new TextValue(element.toString());
        }
        if (element.isJsonArray()) {
            JsonArray arr = element.getAsJsonArray();
            return new TextValue(arr.toString());
        }
        return NullValue.INSTANCE;
    }

    static JsonElement toJson(AstraValue value) {
        if (value == null || value instanceof NullValue) {
            return JsonNull.INSTANCE;
        }
        if (value instanceof BoolValue) {
            return new JsonPrimitive(((BoolValue) value).value());
        }
        if (value instanceof NumberValue) {
            return new JsonPrimitive(((NumberValue) value).value());
        }
        if (value instanceof TextValue) {
            return new JsonPrimitive(((TextValue) value).value());
        }
        if (value instanceof BytesValue) {
            JsonObject obj = new JsonObject();
            obj.addProperty("__bytes__", Base64.getEncoder().encodeToString(((BytesValue) value).data()));
            return obj;
        }
        return JsonNull.INSTANCE;
    }

    default boolean isNull() {
        return this instanceof NullValue;
    }

    default String asDisplayString() {
        if (this instanceof NullValue) {
            return "";
        }
        if (this instanceof BoolValue) {
            return Boolean.toString(((BoolValue) this).value());
        }
        if (this instanceof NumberValue) {
            return ((NumberValue) this).value().stripTrailingZeros().toPlainString();
        }
        if (this instanceof TextValue) {
            return ((TextValue) this).value();
        }
        if (this instanceof BytesValue) {
            return Arrays.toString(((BytesValue) this).data());
        }
        return "";
    }

    default Boolean asBooleanOrNull() {
        if (this instanceof BoolValue boolValue) {
            return boolValue.value();
        }
        if (this instanceof BytesValue bytesValue) {
            for (byte b : bytesValue.data()) {
                if (b != 0) {
                    return true;
                }
            }
            return false;
        }
        return null;
    }

    default Double asNumericDoubleOrNull() {
        if (this instanceof NumberValue numberValue) {
            double numeric = numberValue.value().doubleValue();
            return Double.isFinite(numeric) ? numeric : null;
        }
        if (this instanceof BytesValue bytesValue) {
            byte[] data = bytesValue.data();
            if (data.length == 0) {
                return null;
            }
            if (data.length == 1) {
                return (double) Byte.toUnsignedInt(data[0]);
            }
            return null;
        }
        return null;
    }
}