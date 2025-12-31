#ifndef FILESYSTEM_LOG_H
#define FILESYSTEM_LOG_H

void log_login(const char *username, int success);
void log_logout(const char *username);
void log_register(const char *username, int success);
void log_create_file(const char *username, const char *filename, int success);
void log_read_file(const char *username, const char *filename, int bytes);
void log_write_file(const char *username, const char *filename, int bytes);
void log_delete_file(const char *username, const char *filename, int success);
void log_create_dir(const char *username, const char *dirname, int success);
void log_change_dir(const char *username, const char *dirname, int success);
void log_list_dir(const char *username, const char *dirname, int count);
void log_system_init();
void print_logs();

#endif
