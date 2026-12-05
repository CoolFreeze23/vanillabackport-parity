package com.coolfreeze23.vbparity.fmgmt.api;

import java.net.URI;
import java.util.List;

/** A named schema in {@code components/schemas}. */
public record SchemaComponent<T>(String name, URI ref, Schema<T> schema) {
    public Schema<T> asRef() {
        return Schema.ofRef(this.ref, this.schema.codec());
    }

    public Schema<List<T>> asArray() {
        return Schema.arrayOf(this.asRef(), this.schema.codec());
    }
}
