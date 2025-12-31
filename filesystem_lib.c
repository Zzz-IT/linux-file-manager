#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <fcntl.h>
#include <unistd.h>
#include <sys/stat.h>
#include <dirent.h>
#include <errno.h>
#include <limits.h>
#include "filesystem_log.h"

#ifndef PATH_MAX
#define PATH_MAX 4096
#endif

#define MAX_USERS 10
#define MAX_NAME_LEN 50
#define MAX_PATH_LEN 256
#define BASE_DIR "./filesystem_data"

typedef struct {
    char username[MAX_NAME_LEN];
    char password[MAX_NAME_LEN];
} User;

typedef struct {
    char name[MAX_NAME_LEN];
    int is_dir;
    long size;
} FileInfo;

static User users[MAX_USERS];
static int user_count = 0;
static char current_user[MAX_NAME_LEN] = "";
static char current_dir[MAX_PATH_LEN] = "/";
static int is_admin = 0;

void get_real_path(char *result, const char *relative_path) {
    if (is_admin) {
        if (relative_path[0] == '/') {
            snprintf(result, MAX_PATH_LEN, "%s%s", BASE_DIR, relative_path);
        } else {
            if (strcmp(current_dir, "/") == 0) {
                snprintf(result, MAX_PATH_LEN, "%s/%s", BASE_DIR, relative_path);
            } else {
                snprintf(result, MAX_PATH_LEN, "%s%s/%s", BASE_DIR, current_dir, relative_path);
            }
        }
    } else {
        if (relative_path[0] == '/') {
            snprintf(result, MAX_PATH_LEN, "%s/%s%s", BASE_DIR, current_user, relative_path);
        } else {
            if (strcmp(current_dir, "/") == 0) {
                snprintf(result, MAX_PATH_LEN, "%s/%s/%s", BASE_DIR, current_user, relative_path);
            } else {
                snprintf(result, MAX_PATH_LEN, "%s/%s%s/%s", BASE_DIR, current_user, current_dir, relative_path);
            }
        }
    }
}

int fs_init() {
    // 系统调用：创建目录
    mkdir(BASE_DIR, 0755);
    log_system_init();
    
    char user_file[MAX_PATH_LEN];
    snprintf(user_file, MAX_PATH_LEN, "%s/users.dat", BASE_DIR);
    // 系统调用：打开文件
    int fd = open(user_file, O_RDONLY);
    
    if (fd != -1) {
        // 系统调用：读取文件
        read(fd, &user_count, sizeof(int));
        read(fd, users, sizeof(User) * user_count);
        // 系统调用：关闭文件
        close(fd);
    } else {
        strcpy(users[0].username, "admin");
        strcpy(users[0].password, "admin123");
        strcpy(users[1].username, "user1");
        strcpy(users[1].password, "password1");
        user_count = 2;
        
        char path[MAX_PATH_LEN];
        snprintf(path, MAX_PATH_LEN, "%s/user1", BASE_DIR);
        // 系统调用：创建目录
        mkdir(path, 0755);
        
        // 系统调用：创建并打开文件
        fd = open(user_file, O_WRONLY | O_CREAT | O_TRUNC, 0644);
        if (fd != -1) {
            // 系统调用：写入文件
            write(fd, &user_count, sizeof(int));
            write(fd, users, sizeof(User) * user_count);
            close(fd);
        }
    }
    
    return 0;
}

int fs_login(const char *username, const char *password) {
    for (int i = 0; i < user_count; i++) {
        if (strcmp(users[i].username, username) == 0 &&
            strcmp(users[i].password, password) == 0) {
            strcpy(current_user, username);
            strcpy(current_dir, "/");
            is_admin = (strcmp(username, "admin") == 0);
            log_login(username, 1);
            return 1;
        }
    }
    log_login(username, 0);
    return 0;
}

int fs_register(const char *username, const char *password) {
    if (user_count >= MAX_USERS) {
        log_register(username, 0);
        return -1;
    }
    
    for (int i = 0; i < user_count; i++) {
        if (strcmp(users[i].username, username) == 0) {
            log_register(username, 0);
            return -2;
        }
    }
    
    strcpy(users[user_count].username, username);
    strcpy(users[user_count].password, password);
    user_count++;
    
    char path[MAX_PATH_LEN];
    snprintf(path, MAX_PATH_LEN, "%s/%s", BASE_DIR, username);
    // 系统调用：创建用户目录
    mkdir(path, 0755);
    
    char user_file[MAX_PATH_LEN];
    snprintf(user_file, MAX_PATH_LEN, "%s/users.dat", BASE_DIR);
    // 系统调用：打开文件
    int fd = open(user_file, O_WRONLY | O_CREAT | O_TRUNC, 0644);
    if (fd != -1) {
        // 系统调用：写入用户数据
        write(fd, &user_count, sizeof(int));
        write(fd, users, sizeof(User) * user_count);
        close(fd);
    }
    
    log_register(username, 1);
    return 0;
}

void fs_logout() {
    log_logout(current_user);
    memset(current_user, 0, MAX_NAME_LEN);
    strcpy(current_dir, "/");
    is_admin = 0;
}

const char* fs_get_current_user() {
    return current_user;
}

const char* fs_get_current_dir() {
    return current_dir;
}

int fs_create_file(const char *filename) {
    char real_path[MAX_PATH_LEN];
    get_real_path(real_path, filename);
    
    // 系统调用：创建文件
    int fd = open(real_path, O_WRONLY | O_CREAT | O_EXCL, 0644);
    if (fd == -1) {
        log_create_file(current_user, filename, 0);
        return -1;
    }
    close(fd);
    log_create_file(current_user, filename, 1);
    return 0;
}

int fs_delete_file(const char *filename) {
    char real_path[MAX_PATH_LEN];
    get_real_path(real_path, filename);
    
    // 系统调用：获取文件状态
    struct stat st;
    if (stat(real_path, &st) == -1) {
        log_delete_file(current_user, filename, 0);
        return -1;
    }
    
    int result;
    if (S_ISDIR(st.st_mode)) {
        // 系统调用：打开目录
        DIR *dir = opendir(real_path);
        if (dir) {
            struct dirent *entry;
            int file_count = 0;
            // 系统调用：读取目录条目
            while ((entry = readdir(dir)) != NULL) {
                if (strcmp(entry->d_name, ".") != 0 && strcmp(entry->d_name, "..") != 0) {
                    file_count++;
                    break;
                }
            }
            // 系统调用：关闭目录
            closedir(dir);
            
            if (file_count > 0) {
                log_delete_file(current_user, filename, 0);
                return -2; // 目录不为空
            }
        }
        // 系统调用：删除目录
        result = rmdir(real_path);
    } else {
        // 系统调用：删除文件
        result = unlink(real_path);
    }
    
    log_delete_file(current_user, filename, result == 0);
    return result;
}

int fs_create_dir(const char *dirname) {
    char real_path[MAX_PATH_LEN];
    get_real_path(real_path, dirname);
    // 系统调用：创建目录
    int result = mkdir(real_path, 0755);
    log_create_dir(current_user, dirname, result == 0);
    return result;
}

int fs_change_dir(const char *dirname) {
    if (strcmp(dirname, "..") == 0) {
        if (strcmp(current_dir, "/") == 0) {
            log_change_dir(current_user, dirname, 0);
            return -1;
        }
        
        char *last_slash = strrchr(current_dir, '/');
        if (last_slash == current_dir) {
            strcpy(current_dir, "/");
        } else {
            *last_slash = '\0';
        }
        log_change_dir(current_user, dirname, 1);
        return 0;
    }
    
    char new_dir[MAX_PATH_LEN];
    if (dirname[0] == '/') {
        strcpy(new_dir, dirname);
    } else {
        if (strcmp(current_dir, "/") == 0) {
            snprintf(new_dir, MAX_PATH_LEN, "/%s", dirname);
        } else {
            snprintf(new_dir, MAX_PATH_LEN, "%s/%s", current_dir, dirname);
        }
    }
    
    char real_path[MAX_PATH_LEN];
    get_real_path(real_path, new_dir);
    
    // 系统调用：检查目录是否存在
    DIR *dir = opendir(real_path);
    if (!dir) {
        log_change_dir(current_user, dirname, 0);
        return -1;
    }
    closedir(dir);
    
    strcpy(current_dir, new_dir);
    log_change_dir(current_user, dirname, 1);
    return 0;
}

int fs_list_dir(FileInfo *files, int max_count) {
    char real_path[MAX_PATH_LEN];
    get_real_path(real_path, current_dir);
    
    // 系统调用：打开目录
    DIR *dir = opendir(real_path);
    if (!dir) {
        log_list_dir(current_user, current_dir, -1);
        return -1;
    }
    
    int count = 0;
    struct dirent *entry;
    // 系统调用：读取目录条目
    while ((entry = readdir(dir)) != NULL && count < max_count) {
        if (strcmp(entry->d_name, ".") == 0 || strcmp(entry->d_name, "..") == 0)
            continue;
        
        strcpy(files[count].name, entry->d_name);
        
        char full_path[MAX_PATH_LEN];
        snprintf(full_path, MAX_PATH_LEN, "%s/%s", real_path, entry->d_name);
        
        // 系统调用：获取文件信息
        struct stat st;
        if (stat(full_path, &st) == 0) {
            files[count].is_dir = S_ISDIR(st.st_mode);
            files[count].size = st.st_size;
        }
        
        count++;
    }
    // 系统调用：关闭目录
    closedir(dir);
    log_list_dir(current_user, current_dir, count);
    return count;
}

int fs_read_file(const char *filename, char *buffer, int buffer_size) {
    char real_path[MAX_PATH_LEN];
    get_real_path(real_path, filename);
    
    // 系统调用：打开文件
    int fd = open(real_path, O_RDONLY);
    if (fd == -1) {
        log_read_file(current_user, filename, -1);
        return -1;
    }
    
    // 系统调用：读取文件内容
    int bytes_read = read(fd, buffer, buffer_size - 1);
    if (bytes_read > 0) buffer[bytes_read] = '\0';
    close(fd);
    log_read_file(current_user, filename, bytes_read);
    return bytes_read;
}

int fs_write_file(const char *filename, const char *content) {
    char real_path[MAX_PATH_LEN];
    get_real_path(real_path, filename);
    
    // 系统调用：打开文件
    int fd = open(real_path, O_WRONLY | O_CREAT | O_TRUNC, 0644);
    if (fd == -1) {
        log_write_file(current_user, filename, -1);
        return -1;
    }
    
    int len = strlen(content);
    // 系统调用：写入文件内容
    int bytes_written = write(fd, content, len);
    close(fd);
    log_write_file(current_user, filename, bytes_written);
    return bytes_written;
}
