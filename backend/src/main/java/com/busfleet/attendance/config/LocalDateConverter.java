package com.busfleet.attendance.config;

import com.alibaba.excel.converters.Converter;
import com.alibaba.excel.enums.CellDataTypeEnum;
import com.alibaba.excel.metadata.GlobalConfiguration;
import com.alibaba.excel.metadata.data.ReadCellData;
import com.alibaba.excel.metadata.data.WriteCellData;
import com.alibaba.excel.metadata.property.ExcelContentProperty;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 自定义LocalDate转换器，支持多种日期格式
 */
public class LocalDateConverter implements Converter<LocalDate> {

    private static final DateTimeFormatter[] FORMATTERS = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
            DateTimeFormatter.ofPattern("yyyy.MM.dd"),
            DateTimeFormatter.ofPattern("yyyyMMdd"),
            DateTimeFormatter.ofPattern("yyyy-M-d"),
            DateTimeFormatter.ofPattern("yyyy/M/d")
    };

    @Override
    public Class<?> supportJavaTypeKey() {
        return LocalDate.class;
    }

    @Override
    public CellDataTypeEnum supportExcelTypeKey() {
        return null; // 支持所有类型
    }

    @Override
    public LocalDate convertToJavaData(ReadCellData<?> cellData, ExcelContentProperty contentProperty,
                                        GlobalConfiguration globalConfiguration) {
        if (cellData == null) {
            return null;
        }

        switch (cellData.getType()) {
            case NUMBER:
                // Excel日期是数字格式（从1900-01-01开始的天数）
                Double numberValue = cellData.getNumberValue().doubleValue();
                // Excel的日期起始点是1899-12-30
                return LocalDate.of(1899, 12, 30).plusDays(numberValue.longValue());
            case STRING:
                String stringValue = cellData.getStringValue();
                if (stringValue == null || stringValue.trim().isEmpty()) {
                    return null;
                }
                stringValue = stringValue.trim();
                // 尝试多种格式解析
                for (DateTimeFormatter formatter : FORMATTERS) {
                    try {
                        return LocalDate.parse(stringValue, formatter);
                    } catch (DateTimeParseException ignored) {
                    }
                }
                // 尝试解析带时间的格式
                try {
                    return LocalDateTime.parse(stringValue, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")).toLocalDate();
                } catch (DateTimeParseException ignored) {
                }
                throw new RuntimeException("无法解析日期: " + stringValue + "，请使用yyyy-MM-dd格式");
            default:
                return null;
        }
    }

    @Override
    public WriteCellData<?> convertToExcelData(LocalDate value, ExcelContentProperty contentProperty,
                                                GlobalConfiguration globalConfiguration) {
        if (value == null) {
            return new WriteCellData<>("");
        }
        return new WriteCellData<>(value.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
    }
}
