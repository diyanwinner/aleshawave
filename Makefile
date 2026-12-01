.PHONY: build adbinstall release lint detekt clean

NEWPIPEEXTRACTOR_REPO := https://github.com/TeamNewPipe/NewPipeExtractor
NEWPIPEEXTRACTOR_REF := caae86c943857cc6e1a762e3488d6a14e9cf7800
NEWPIPEEXTRACTOR_DIR := build/newpipeextractor
NEWPIPEEXTRACTOR_PATCH := patches/newpipeextractor.patch
NEWPIPEEXTRACTOR_ANDROID10_PATCH := patches/newpipeextractor-android10.patch

build: $(NEWPIPEEXTRACTOR_DIR)
	NEWPIPE_EXTRACTOR_DIR=$(NEWPIPEEXTRACTOR_DIR) ./gradlew assembleHttp3Debug

adbinstall: $(NEWPIPEEXTRACTOR_DIR)
	NEWPIPE_EXTRACTOR_DIR=$(NEWPIPEEXTRACTOR_DIR) ./gradlew installHttp3Debug

release: $(NEWPIPEEXTRACTOR_DIR)
	NEWPIPE_EXTRACTOR_DIR=$(NEWPIPEEXTRACTOR_DIR) ./gradlew --no-daemon assembleHttp3Release
	NEWPIPE_EXTRACTOR_DIR=$(NEWPIPEEXTRACTOR_DIR) ./gradlew --no-daemon assembleHttp2OnlyRelease

lint: $(NEWPIPEEXTRACTOR_DIR)
	NEWPIPE_EXTRACTOR_DIR=$(NEWPIPEEXTRACTOR_DIR) ./gradlew lint

detekt: $(NEWPIPEEXTRACTOR_DIR)
	NEWPIPE_EXTRACTOR_DIR=$(NEWPIPEEXTRACTOR_DIR) ./gradlew detekt

$(NEWPIPEEXTRACTOR_DIR):
	mkdir -p build
	git clone --no-checkout $(NEWPIPEEXTRACTOR_REPO) $(NEWPIPEEXTRACTOR_DIR)
	git -C $(NEWPIPEEXTRACTOR_DIR) checkout --detach $(NEWPIPEEXTRACTOR_REF)
	@if [ -f "$(NEWPIPEEXTRACTOR_PATCH)" ]; then \
		if git -C $(NEWPIPEEXTRACTOR_DIR) apply --check ../../$(NEWPIPEEXTRACTOR_PATCH); then \
			git -C $(NEWPIPEEXTRACTOR_DIR) apply ../../$(NEWPIPEEXTRACTOR_PATCH); \
		fi; \
	fi
	@if [ -f "$(NEWPIPEEXTRACTOR_ANDROID10_PATCH)" ]; then \
		if git -C $(NEWPIPEEXTRACTOR_DIR) apply --check ../../$(NEWPIPEEXTRACTOR_ANDROID10_PATCH); then \
			git -C $(NEWPIPEEXTRACTOR_DIR) apply ../../$(NEWPIPEEXTRACTOR_ANDROID10_PATCH); \
		fi; \
	fi

clean:
	rm -rf build
