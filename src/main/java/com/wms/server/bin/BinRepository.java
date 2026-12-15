package com.wms.server.bin;

import com.wms.common.Bin;

import java.util.List;
import java.util.Optional;

/** where bins are kept. interface so tests and later a database can swap the csv */
public interface BinRepository {

    List<Bin> findAll();

    Optional<Bin> findById(String id);

    /** adds a new bin or replaces the one with the same id */
    void save(Bin bin);
}
