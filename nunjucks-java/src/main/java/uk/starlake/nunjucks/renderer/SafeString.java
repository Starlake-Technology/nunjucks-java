package uk.starlake.nunjucks.renderer;

public class SafeString {

    private final String value;

    public SafeString(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o instanceof SafeString) {
            return value.equals(((SafeString) o).value);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }
}
