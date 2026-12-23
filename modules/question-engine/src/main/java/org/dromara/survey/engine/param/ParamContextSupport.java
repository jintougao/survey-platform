package org.dromara.survey.engine.param;

/**
 * 参数读取辅助：按规则字段名（userType/deptId/deptName/postId/postName/extra.*）取值
 */
public final class ParamContextSupport {

    /**
     * 私有构造，工具类禁止实例化
     */
    private ParamContextSupport() {
    }

    /**
     * 按参数名读取参数上下文值（内置字段或扩展字段）
     */
    public static String value(ParamContext ctx, String name) {
        if (ctx == null || name == null) {
            return null;
        }
        return switch (name) {
            case "userType" -> ctx.userType();
            case "deptId" -> ctx.deptId() == null ? null : String.valueOf(ctx.deptId());
            case "deptName" -> ctx.deptName();
            case "postId" -> ctx.postId() == null ? null : String.valueOf(ctx.postId());
            case "postName" -> ctx.postName();
            default -> ctx.extra() == null ? null : ctx.extra().get(name);
        };
    }
}
