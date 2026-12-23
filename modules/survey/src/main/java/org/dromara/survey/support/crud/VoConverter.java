package org.dromara.survey.support.crud;

import org.dromara.common.core.utils.MapstructUtils;

import java.util.List;

/**
 * VO ↔ DTO 转换门面（MapStruct Plus 编译期生成，集中收口）
 */
public final class VoConverter {

    /**
     * 私有构造，工具类禁止实例化
     */
    private VoConverter() {
    }

    /**
     * 将 DTO 转换为 VO
     */
    public static <T> T toVo(Object dto, Class<T> voClass) {
        return dto == null ? null : MapstructUtils.convert(dto, voClass);
    }

    /**
     * 将 DTO 列表转换为 VO 列表
     */
    public static <T> List<T> toVoList(List<?> list, Class<T> voClass) {
        return list == null ? List.of() : MapstructUtils.convert(list, voClass);
    }

    /**
     * 将 VO 转换为 DTO
     */
    public static <T> T toDto(Object vo, Class<T> dtoClass) {
        return vo == null ? null : MapstructUtils.convert(vo, dtoClass);
    }

    /**
     * 将 VO 列表转换为 DTO 列表
     */
    public static <T> List<T> toDtoList(List<?> list, Class<T> dtoClass) {
        return list == null ? List.of() : MapstructUtils.convert(list, dtoClass);
    }
}
