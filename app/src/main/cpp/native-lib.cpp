#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <algorithm>
#include "llama.h"

static llama_model* model = nullptr;
static llama_context* context = nullptr;
static llama_sampler* sampler = nullptr;
static const llama_vocab* vocab = nullptr;
static std::mutex engine_mutex;

extern "C"
JNIEXPORT jstring JNICALL
Java_com_nothingai_app_MainActivity_nativeLoadModel(
        JNIEnv* env, jobject, jstring path) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    if (context) {
        llama_free(context);
        context = nullptr;
    }
    if (model) {
        llama_model_free(model);
        model = nullptr;
    }

    const char* file = env->GetStringUTFChars(path, nullptr);
    llama_backend_init();

    llama_model_params mp = llama_model_default_params();
    model = llama_model_load_from_file(file, mp);
    env->ReleaseStringUTFChars(path, file);

    if (!model) {
        return env->NewStringUTF("CHYBA: Model sa nepodarilo nacitat.");
    }

    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = 2048;
    cp.n_batch = 512;
    cp.n_threads = 4;
    cp.n_threads_batch = 4;

    context = llama_init_from_model(model, cp);

    if (!context) {
        llama_model_free(model);
        model = nullptr;
        return env->NewStringUTF("CHYBA: Nepodarilo sa vytvorit kontext.");
    }

    vocab = llama_model_get_vocab(model);
    sampler = llama_sampler_init_greedy();

    if (!sampler) {
        llama_free(context);
        llama_model_free(model);
        context = nullptr;
        model = nullptr;
        return env->NewStringUTF("CHYBA: Sampler sa nepodarilo vytvorit.");
    }

    return env->NewStringUTF("LLAMA ENGINE READY");
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_nothingai_app_MainActivity_nativeGenerate(
        JNIEnv* env, jobject, jstring input) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    if (!model || !context || !sampler || !vocab) {
        return env->NewStringUTF("Najprv nacitaj AI model.");
    }

    const char* userText = env->GetStringUTFChars(input, nullptr);

    std::string prompt =
        "<|im_start|>system\n"
        "You are NOTHING AI. Answer helpfully and clearly. "
        "Do not display internal reasoning. Be concise.\n"
        "<|im_end|>\n"
        "<|im_start|>user\n" +
        std::string(userText) +
        " /no_think\n<|im_end|>\n"
        "<|im_start|>assistant\n";

    env->ReleaseStringUTFChars(input, userText);

    std::vector<llama_token> tokens(prompt.size() + 16);

    int32_t count = llama_tokenize(
        vocab, prompt.c_str(), (int32_t)prompt.size(),
        tokens.data(), (int32_t)tokens.size(), true, true);

    if (count < 0) {
        tokens.resize(-count);
        count = llama_tokenize(
            vocab, prompt.c_str(), (int32_t)prompt.size(),
            tokens.data(), (int32_t)tokens.size(), true, true);
    }

    if (count <= 0) {
        return env->NewStringUTF("CHYBA: Tokenizacia vstupu.");
    }

    tokens.resize(count);
    llama_sampler_reset(sampler);

    llama_batch batch = llama_batch_get_one(
        tokens.data(), (int32_t)tokens.size());

    if (llama_decode(context, batch) != 0) {
        return env->NewStringUTF("CHYBA: Spracovanie promptu zlyhalo.");
    }

    std::string answer;
    char piece[512];

    for (int i = 0; i < 256; ++i) {
        llama_token token = llama_sampler_sample(sampler, context, -1);

        if (llama_vocab_is_eog(vocab, token)) {
            break;
        }

        llama_sampler_accept(sampler, token);

        int n = llama_token_to_piece(
            vocab, token, piece, sizeof(piece), 0, false);

        if (n > 0) {
            answer.append(piece, n);
        } else if (n < 0) {
            std::vector<char> larger(-n);
            n = llama_token_to_piece(
                vocab, token, larger.data(), (int32_t)larger.size(), 0, false);
            if (n > 0) answer.append(larger.data(), n);
        }

        llama_token next = token;
        llama_batch nextBatch = llama_batch_get_one(&next, 1);

        if (llama_decode(context, nextBatch) != 0) {
            break;
        }
    }

    if (answer.empty()) {
        answer = "Model nevygeneroval odpoved.";
    }

    return env->NewStringUTF(answer.c_str());
}

extern "C"
JNIEXPORT void JNICALL
Java_com_nothingai_app_MainActivity_nativeUnloadModel(
        JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(engine_mutex);

    if (sampler) {
        llama_sampler_free(sampler);
        sampler = nullptr;
    }
    if (context) {
        llama_free(context);
        context = nullptr;
    }
    if (model) {
        llama_model_free(model);
        model = nullptr;
    }
    vocab = nullptr;
}
