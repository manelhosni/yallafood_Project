package com.yallafood.menuservice.service;

import com.mongodb.client.gridfs.model.GridFSFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

@Service
public class PlatImageStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final GridFsTemplate gridFsTemplate;
    private final long maxFileSize;

    public PlatImageStorageService(
            GridFsTemplate gridFsTemplate,
            @Value("${menu.images.max-file-size:5242880}") long maxFileSize) {
        this.gridFsTemplate = gridFsTemplate;
        this.maxFileSize = maxFileSize;
    }

    public void replace(String platId, MultipartFile image) {
        validate(image);

        Query byPlat = Query.query(Criteria.where("metadata.platId").is(platId));
        GridFSFile previous = gridFsTemplate.findOne(byPlat);
        String contentType = image.getContentType().toLowerCase(Locale.ROOT);
        try {
            gridFsTemplate.store(
                    image.getInputStream(),
                    "plat-" + platId,
                    contentType,
                    new org.bson.Document("platId", platId).append("contentType", contentType));
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de lire le fichier image envoyé.", exception);
        }

        if (previous != null) {
            gridFsTemplate.delete(Query.query(Criteria.where("_id").is(previous.getObjectId())));
        }
    }

    public void validate(MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sélectionnez une image.");
        }
        if (image.getSize() > maxFileSize) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE, "L'image dépasse la taille maximale autorisée.");
        }

        String contentType = image.getContentType();
        if (!StringUtils.hasText(contentType)
                || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Formats acceptés : JPEG, PNG et WebP.");
        }
    }

    public StoredImage findImage(String platId) {
        GridFSFile file = gridFsTemplate.findOne(
                Query.query(Criteria.where("metadata.platId").is(platId)));
        if (file == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Image introuvable pour le plat : " + platId);
        }
        org.bson.Document metadata = file.getMetadata();
        String contentType = metadata == null ? null : metadata.getString("contentType");
        if (!StringUtils.hasText(contentType)) {
            throw new IllegalStateException("Le type de l'image du plat est absent des métadonnées.");
        }
        return new StoredImage(gridFsTemplate.getResource(file), contentType);
    }

    public void delete(String platId) {
        gridFsTemplate.delete(Query.query(Criteria.where("metadata.platId").is(platId)));
    }

    public record StoredImage(GridFsResource resource, String contentType) {
    }
}
