package com.wms.common;

/** physical state of a bin. overflow is not here, it is seen from fillPercent */
public enum BinCondition {
    GOOD,
    DAMAGED,
    MISSING
}
