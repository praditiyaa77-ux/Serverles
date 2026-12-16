#include <jni.h>
#include <pty.h>
#include <unistd.h>
#include <signal.h>
#include <sys/ioctl.h>
#include <sys/wait.h>
#include <cerrno>
#include <string>
#include <vector>

static std::vector<std::string> toVec(JNIEnv* e, jobjectArray a) {
    std::vector<std::string> v;
    if (!a) return v;
    jsize n = e->GetArrayLength(a);
    for (jsize i = 0; i < n; i++) {
        jstring s = (jstring) e->GetObjectArrayElement(a, i);
        const char* c = e->GetStringUTFChars(s, nullptr);
        v.emplace_back(c);
        e->ReleaseStringUTFChars(s, c);
        e->DeleteLocalRef(s);
    }
    return v;
}

static std::vector<char*> ptrs(std::vector<std::string>& v) {
    std::vector<char*> p;
    for (auto& s : v) p.push_back(const_cast<char*>(s.c_str()));
    p.push_back(nullptr);
    return p;
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_emy_botserver_terminal_Pty_start(JNIEnv* e, jclass, jstring jcmd, jobjectArray jargs,
                                          jobjectArray jenv, jstring jcwd, jint rows, jint cols) {
    // Semua alokasi dilakukan sebelum fork; anak hanya memanggil chdir/execve.
    const char* c1 = e->GetStringUTFChars(jcmd, nullptr);
    std::string cmd = c1;
    e->ReleaseStringUTFChars(jcmd, c1);
    const char* c2 = e->GetStringUTFChars(jcwd, nullptr);
    std::string cwd = c2;
    e->ReleaseStringUTFChars(jcwd, c2);
    auto args = toVec(e, jargs);
    auto envs = toVec(e, jenv);
    auto argv = ptrs(args);
    auto envp = ptrs(envs);

    struct winsize ws = {(unsigned short) rows, (unsigned short) cols, 0, 0};
    int fd = -1;
    pid_t pid = forkpty(&fd, nullptr, nullptr, &ws);
    if (pid < 0) return nullptr;
    if (pid == 0) {
        if (chdir(cwd.c_str()) != 0) { /* lanjut di cwd bawaan */ }
        execve(cmd.c_str(), argv.data(), envp.data());
        _exit(127);
    }
    jlong r[2] = {fd, pid};
    jlongArray out = e->NewLongArray(2);
    e->SetLongArrayRegion(out, 0, 2, r);
    return out;
}

extern "C" JNIEXPORT void JNICALL
Java_com_emy_botserver_terminal_Pty_resize(JNIEnv*, jclass, jint fd, jint rows, jint cols) {
    struct winsize ws = {(unsigned short) rows, (unsigned short) cols, 0, 0};
    ioctl(fd, TIOCSWINSZ, &ws);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_emy_botserver_terminal_Pty_waitFor(JNIEnv*, jclass, jint pid) {
    int st = 0;
    pid_t r;
    do { r = waitpid(pid, &st, 0); } while (r < 0 && errno == EINTR);
    if (r < 0) return -1;
    return WIFEXITED(st) ? WEXITSTATUS(st) : 128 + WTERMSIG(st);
}

extern "C" JNIEXPORT void JNICALL
Java_com_emy_botserver_terminal_Pty_kill(JNIEnv*, jclass, jint pid, jint sig) {
    if (kill(-pid, sig) != 0) kill(pid, sig);
}
