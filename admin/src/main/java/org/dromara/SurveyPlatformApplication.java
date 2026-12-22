package org.dromara;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;

/**
 * 启动程序
 *
 * @author Lion Li
 */

@SpringBootApplication
public class SurveyPlatformApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(SurveyPlatformApplication.class);
        application.setApplicationStartup(new BufferingApplicationStartup(2048));
        application.run(args);
        System.out.println("(♥◠‿◠)ﾉﾞ  北大医院满意度问卷调查系统启动成功   ლ(´ڡ`ლ)ﾞ");
        System.out.println("接口文档url： http://localhost:8091/survey/v3/api-docs ");
    }

}
