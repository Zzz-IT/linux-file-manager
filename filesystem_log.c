#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include <stdarg.h>
#include "filesystem_log.h"

#define LOG_FILE "./filesystem_data/system.log"
#define MAX_LOG_LEN 512

typedef enum {
    LOG_INFO,
    LOG_AUTH,
    LOG_OP,
    LOG_ERROR
} LogLevel;

static const char* get_log_level_str(LogLevel level) {
    switch(level) {
        case LOG_INFO:  return "INFO";
        case LOG_AUTH:  return "AUTH";
        case LOG_OP:    return "OP";
        case LOG_ERROR: return "ERROR";
        default:        return "UNKNOWN";
    }
}

static void get_timestamp(char *buffer, size_t size) {
    time_t now = time(NULL);
    struct tm *t = localtime(&now);
    strftime(buffer, size, "%Y-%m-%d %H:%M:%S", t);
}

static void write_log(LogLevel level, const char *user, const char *format, ...) {
    FILE *log_file = fopen(LOG_FILE, "a");
    if (!log_file) return;
    
    char timestamp[32];
    get_timestamp(timestamp, sizeof(timestamp));
    
    char message[MAX_LOG_LEN];
    va_list args;
    va_start(args, format);
    vsnprintf(message, MAX_LOG_LEN, format, args);
    va_end(args);
    
    fprintf(log_file, "[%s] [%s] [%s] %s\n", 
            timestamp, get_log_level_str(level), 
            user ? user : "SYSTEM", message);
    
    fclose(log_file);
}

void log_login(const char *username, int success) {
    if (success) {
        write_log(LOG_AUTH, username, "用户登录成功");
    } else {
        write_log(LOG_ERROR, username, "用户登录失败");
    }
}

void log_logout(const char *username) {
    write_log(LOG_AUTH, username, "用户登出");
}

void log_register(const char *username, int success) {
    if (success) {
        write_log(LOG_AUTH, username, "用户注册成功");
    } else {
        write_log(LOG_ERROR, username, "用户注册失败");
    }
}

void log_create_file(const char *username, const char *filename, int success) {
    if (success) {
        write_log(LOG_OP, username, "创建文件: %s | 系统调用: open(O_CREAT|O_EXCL)", filename);
    } else {
        write_log(LOG_ERROR, username, "创建文件失败: %s | 系统调用: open()", filename);
    }
}

void log_read_file(const char *username, const char *filename, int bytes) {
    if (bytes >= 0) {
        write_log(LOG_OP, username, "读取文件: %s (%d bytes) | 系统调用: read()", filename, bytes);
    } else {
        write_log(LOG_ERROR, username, "读取文件失败: %s | 系统调用: read()", filename);
    }
}

void log_write_file(const char *username, const char *filename, int bytes) {
    if (bytes >= 0) {
        write_log(LOG_OP, username, "写入文件: %s (%d bytes) | 系统调用: write()", filename, bytes);
    } else {
        write_log(LOG_ERROR, username, "写入文件失败: %s | 系统调用: write()", filename);
    }
}

void log_delete_file(const char *username, const char *filename, int success) {
    if (success) {
        write_log(LOG_OP, username, "删除: %s | 系统调用: unlink()/rmdir()", filename);
    } else {
        write_log(LOG_ERROR, username, "删除失败: %s | 系统调用: unlink()/rmdir()", filename);
    }
}

void log_create_dir(const char *username, const char *dirname, int success) {
    if (success) {
        write_log(LOG_OP, username, "创建目录: %s | 系统调用: mkdir()", dirname);
    } else {
        write_log(LOG_ERROR, username, "创建目录失败: %s | 系统调用: mkdir()", dirname);
    }
}

void log_change_dir(const char *username, const char *dirname, int success) {
    if (success) {
        write_log(LOG_OP, username, "切换目录: %s | 系统调用: opendir()", dirname);
    } else {
        write_log(LOG_ERROR, username, "切换目录失败: %s | 系统调用: opendir()", dirname);
    }
}

void log_list_dir(const char *username, const char *dirname, int count) {
    if (count >= 0) {
        write_log(LOG_OP, username, "列出目录: %s (%d 项) | 系统调用: readdir()", dirname, count);
    } else {
        write_log(LOG_ERROR, username, "列出目录失败: %s | 系统调用: readdir()", dirname);
    }
}

void log_system_init() {
    write_log(LOG_INFO, NULL, "文件系统初始化 | 系统调用: mkdir(), open()");
}

void print_logs() {
    FILE *log_file = fopen(LOG_FILE, "r");
    if (!log_file) {
        printf("无法打开日志文件\n");
        return;
    }
    
    char line[MAX_LOG_LEN];
    printf("\n========== 系统日志 ==========\n");
    while (fgets(line, sizeof(line), log_file)) {
        printf("%s", line);
    }
    printf("==============================\n\n");
    
    fclose(log_file);
}
