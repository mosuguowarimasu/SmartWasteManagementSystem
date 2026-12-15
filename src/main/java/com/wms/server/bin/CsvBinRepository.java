package com.wms.server.bin;

import com.wms.common.Bin;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** bins in a csv file: id,location,condition,fillPercent,x,y */
public class CsvBinRepository implements BinRepository {

    public static final String HEADER = "id,location,condition,fillPercent,x,y";

    public CsvBinRepository(Path file) {
    }

    @Override
    public List<Bin> findAll() {
        throw new UnsupportedOperationException("not implemented");
    }

    @Override
    public Optional<Bin> findById(String id) {
        throw new UnsupportedOperationException("not implemented");
    }

    @Override
    public void save(Bin bin) {
        throw new UnsupportedOperationException("not implemented");
    }
}
