package org.dromara.survey.engine.param;

/**
 * 参数读取辅助：按规则字段名（userType/deptId/deptName/postId/postName/extra.*）取值
 */
public final class ParamContextSupport {

    private ParamContextSupport() {
    }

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
