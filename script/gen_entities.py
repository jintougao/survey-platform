# -*- coding: utf-8 -*-
"""从 survey_schema.sql 生成实体 / Mapper / DTO（一次性脚手架生成器）"""
import io
import os
import re

SQL = r"E:/workspace/中国移动/survey-platform/script/sql/survey_schema.sql"
ROOT = r"E:/workspace/中国移动/survey-platform/modules/survey/src/main/java/org/dromara/survey"

# table -> (domain, className)
TABLES = {
    # 投放 / 回收扩展
    "survey_delivery": ("collect", "SurveyDelivery"),
    "survey_delivery_rule": ("collect", "SurveyDeliveryRule"),
    "survey_delivery_log": ("collect", "SurveyDeliveryLog"),
    "survey_channel_bind": ("collect", "SurveyChannelBind"),
    "survey_defense_log": ("collect", "SurveyDefenseLog"),
    # 对象中心
    "survey_patient": ("collect", "SurveyPatient"),
    "survey_contact_group": ("collect", "SurveyContactGroup"),
    "survey_contact": ("collect", "SurveyContact"),
    "survey_contact_field": ("collect", "SurveyContactField"),
    "survey_employee": ("collect", "SurveyEmployee"),
    # 模板
    "survey_template": ("survey", "SurveyTemplate"),
    "survey_template_version": ("survey", "SurveyTemplateVersion"),
    "survey_template_version_question": ("survey", "SurveyTemplateVersionQuestion"),
    # 附件
    "survey_file": ("support", "SurveyFile"),
    # 分析
    "survey_metric": ("analysis", "SurveyMetric"),
    "survey_ai_analysis": ("analysis", "SurveyAiAnalysis"),
    "survey_dashboard": ("analysis", "SurveyDashboard"),
    "survey_dashboard_component": ("analysis", "SurveyDashboardComponent"),
    "survey_push_task": ("analysis", "SurveyPushTask"),
    "survey_push_log": ("analysis", "SurveyPushLog"),
    "survey_journey": ("analysis", "SurveyJourney"),
    "survey_journey_node": ("analysis", "SurveyJourneyNode"),
    "survey_import_batch": ("analysis", "SurveyImportBatch"),
    "survey_import_item": ("analysis", "SurveyImportItem"),
    "survey_report": ("analysis", "SurveyReport"),
    # 运营
    "survey_ticket": ("operation", "SurveyTicket"),
    "survey_ticket_flow": ("operation", "SurveyTicketFlow"),
    "survey_ticket_source": ("operation", "SurveyTicketSource"),
    "survey_ticket_trigger_rule": ("operation", "SurveyTicketTriggerRule"),
    "survey_praise": ("operation", "SurveyPraise"),
    # 集成与开放
    "survey_open_app": ("integration", "SurveyOpenApp"),
    "survey_open_call_log": ("integration", "SurveyOpenCallLog"),
    "survey_event_rule": ("integration", "SurveyEventRule"),
    "survey_webhook_config": ("integration", "SurveyWebhookConfig"),
    "survey_webhook_log": ("integration", "SurveyWebhookLog"),
    "survey_event_outbox": ("integration", "SurveyEventOutbox"),
}

TYPE_MAP = {
    "bigint": "Long",
    "int": "Integer",
    "integer": "Integer",
    "tinyint": "Integer",
    "smallint": "Integer",
    "mediumint": "Integer",
    "varchar": "String",
    "char": "String",
    "text": "String",
    "longtext": "String",
    "mediumtext": "String",
    "json": "String",
    "datetime": "Date",
    "date": "Date",
    "timestamp": "Date",
    "time": "Date",
    "decimal": "BigDecimal",
    "numeric": "BigDecimal",
    "double": "Double",
    "float": "Double",
    "bit": "Integer",
}

AUDIT = {"creator", "create_time", "updater", "update_time"}


def parse_tables(sql):
    result = {}
    for m in re.finditer(r"create table (\w+) \((.*?)\n\) engine=", sql, re.S):
        name, body = m.group(1), m.group(2)
        cols = []
        for raw in body.split("\n"):
            line = raw.strip()
            if not line or line.startswith("--"):
                continue
            if re.match(r"^(constraint|primary key|unique key|key |index )", line, re.I):
                continue
            parts = line.split(None, 2)
            if len(parts) < 2:
                continue
            col, sqltype = parts[0], parts[1]
            rest = parts[2] if len(parts) > 2 else ""
            comment = ""
            cm = re.search(r"comment\s+'((?:[^']|'')*)'", rest)
            if cm:
                comment = cm.group(1).replace("''", "'")
            base_type = re.match(r"([a-z]+)", sqltype.lower())
            base_type = base_type.group(1) if base_type else "varchar"
            java_type = TYPE_MAP.get(base_type, "String")
            cols.append((col, java_type, comment))
        result[name] = cols
    return result


def camel(col):
    parts = [p for p in col.split("_") if p != ""]
    if not parts:
        return col
    out = parts[0] + "".join(p[:1].upper() + p[1:] for p in parts[1:])
    return out


def camel_class(table):
    return "".join(p[:1].upper() + p[1:] for p in table.split("_") if p)


def write(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with io.open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(content)


def main():
    sql = io.open(SQL, encoding="utf-8").read()
    parsed = parse_tables(sql)
    for table, (domain, cls) in TABLES.items():
        if table not in parsed:
            print("MISSING TABLE", table)
            continue
        cols = parsed[table]
        col_names = {c[0] for c in cols}
        use_base = AUDIT.issubset(col_names) and "id" in col_names
        fields = [(c, t, cm) for (c, t, cm) in cols if not (use_base and c in AUDIT)]
        # entity
        imports = ["com.baomidou.mybatisplus.annotation.TableId",
                   "com.baomidou.mybatisplus.annotation.TableName",
                   "com.baomidou.mybatisplus.annotation.TableField",
                   "com.baomidou.mybatisplus.annotation.FieldFill",
                   "lombok.Data"]
        types = {t for (_, t, _) in fields}
        if use_base:
            imports += ["lombok.EqualsAndHashCode",
                        "org.dromara.survey.support.domain.SurveyBaseEntity"]
        else:
            imports += ["java.io.Serial", "java.io.Serializable"]
        if "Date" in types:
            imports.append("java.util.Date")
        if "BigDecimal" in types:
            imports.append("java.math.BigDecimal")

        pkg = f"org.dromara.survey.{domain}.domain"
        ent = [f"package {pkg};", ""]
        for imp in imports:
            ent.append(f"import {imp};")
        ent.append("")
        ent.append(f"/**")
        ent.append(f" * {table} 实体（由 DDL 生成）")
        ent.append(f" */")
        ent.append("@Data")
        if use_base:
            ent.append("@EqualsAndHashCode(callSuper = true)")
        ent.append(f'@TableName("{table}")')
        ext = " extends SurveyBaseEntity" if use_base else " implements Serializable"
        ent.append(f"public class {cls}{ext} {{")
        ent.append("")
        if not use_base:
            ent.append("    @Serial")
            ent.append("    private static final long serialVersionUID = 1L;")
            ent.append("")
        for col, jtype, comment in fields:
            prop = camel(col)
            ann = []
            if col == "id":
                ann.append('@TableId("id")')
            elif prop != col:
                ann.append(f'@TableField("{col}")')
            if comment:
                ent.append(f"    /** {comment} */")
            for a in ann:
                ent.append(f"    {a}")
            ent.append(f"    private {jtype} {prop};")
        ent.append("}")
        ent.append("")
        write(os.path.join(ROOT, domain, "domain", f"{cls}.java"), "\n".join(ent))

        # mapper
        mpkg = f"org.dromara.survey.{domain}.mapper"
        mapper = f"""package {mpkg};

import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import {pkg}.{cls};
import org.dromara.survey.{domain}.service.dto.{cls}Dto;

/**
 * {table} Mapper
 */
public interface {cls}Mapper extends BaseMapperPlus<{cls}, {cls}Dto> {{
}}
"""
        write(os.path.join(ROOT, domain, "mapper", f"{cls}Mapper.java"), mapper)

        # dto
        dpkg = f"org.dromara.survey.{domain}.service.dto"
        dim = ["io.github.linpeilie.annotations.AutoMapper", "lombok.Data",
               "java.io.Serial", "java.io.Serializable"]
        if "Date" in types:
            dim.append("java.util.Date")
        if "BigDecimal" in types:
            dim.append("java.math.BigDecimal")
        dto = [f"package {dpkg};", ""]
        for imp in dim:
            dto.append(f"import {imp};")
        dto.append(f"import {pkg}.{cls};")
        dto.append("")
        dto.append("/**")
        dto.append(f" * {table} DTO")
        dto.append(" */")
        dto.append("@Data")
        dto.append(f"@AutoMapper(target = {cls}.class)")
        dto.append(f"public class {cls}Dto implements Serializable {{")
        dto.append("    @Serial")
        dto.append("    private static final long serialVersionUID = 1L;")
        for col, jtype, comment in fields:
            prop = camel(col)
            dto.append(f"    private {jtype} {prop};")
        dto.append("}")
        dto.append("")
        write(os.path.join(ROOT, domain, "service", "dto", f"{cls}Dto.java"), "\n".join(dto))
        print("generated", table, "->", cls, "base" if use_base else "plain", len(fields), "fields")


if __name__ == "__main__":
    main()
